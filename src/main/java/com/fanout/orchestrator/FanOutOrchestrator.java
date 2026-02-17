package com.fanout.orchestrator;

import com.fanout.ingestion.CsvFileReader;
import com.fanout.model.Record;
import com.fanout.observability.MetricsReporter;
import com.fanout.sinks.Sink;
import com.fanout.transformation.Transformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.*;

public class FanOutOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(FanOutOrchestrator.class);

    private final CsvFileReader reader;
    private final List<Sink> sinks;
    private final List<Transformer> transformers;
    private final MetricsReporter metrics;
    private final int maxRetries;
    private final int queueCapacity;
    private final int threadPoolSize;

    // Dead Letter Queue — records that failed all retries
    private final List<String> deadLetterQueue = Collections.synchronizedList(new ArrayList<>());

    public FanOutOrchestrator(
        CsvFileReader reader,
        List<Sink> sinks,
        List<Transformer> transformers,
        MetricsReporter metrics,
        int maxRetries,
        int queueCapacity,
        int threadPoolSize
    ) {
        this.reader = reader;
        this.sinks = sinks;
        this.transformers = transformers;
        this.metrics = metrics;
        this.maxRetries = maxRetries;
        this.queueCapacity = queueCapacity;
        this.threadPoolSize = threadPoolSize;

        // Register all sinks with metrics
        sinks.forEach(s -> metrics.registerSink(s.getName()));
    }

    public void run() throws Exception {
        // Use Virtual Threads (Java 21) for high concurrency
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

        // BlockingQueue provides BACKPRESSURE
        // If queue is full, reader blocks — preventing OOM
        BlockingQueue<Record> queue = new LinkedBlockingQueue<>(queueCapacity);
        Record POISON_PILL = new Record("__END__", Map.of());

        metrics.start(5);
        log.info("Fan-out engine starting with {} sinks...", sinks.size());

        // PRODUCER: reads file and puts records into queue
        Future<?> producer = executor.submit(() -> {
            try {
                reader.stream(record -> {
                    try {
                        queue.put(record); // BLOCKS if queue is full (backpressure!)
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
                queue.put(POISON_PILL); // Signal: no more records
            } catch (Exception e) {
                log.error("Producer error", e);
                try { queue.put(POISON_PILL); } catch (InterruptedException ie) {}
            }
        });

        // CONSUMERS: take from queue and fan-out to all sinks in parallel
        List<Future<?>> consumers = new ArrayList<>();
        int numConsumers = Math.max(1, threadPoolSize - 1);

        for (int i = 0; i < numConsumers; i++) {
            consumers.add(executor.submit(() -> {
                while (true) {
                    try {
                        Record record = queue.take();

                        // Poison pill detected — put it back for other consumers
                        if ("__END__".equals(record.getId())) {
                            queue.put(record);
                            break;
                        }

                        // Fan-out: send to ALL sinks in parallel
                        List<CompletableFuture<Void>> futures = new ArrayList<>();

                        for (int j = 0; j < sinks.size(); j++) {
                            final Sink sink = sinks.get(j);
                            final Transformer transformer = transformers.get(j);
                            final Record rec = record;

                            futures.add(CompletableFuture.runAsync(() -> {
                                String transformed = transformer.transform(rec);
                                sendWithRetry(sink, transformed, rec.getId());
                            }, executor));
                        }

                        // Wait for all sinks to finish this record
                        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }));
        }

        // Wait for producer to finish reading
        producer.get();

        // Wait for all consumers to finish
        for (Future<?> c : consumers) c.get();

        executor.shutdown();
        metrics.stop();

        log.info("Processing complete! Dead Letter Queue size: {}", deadLetterQueue.size());
        if (!deadLetterQueue.isEmpty()) {
            log.warn("Failed records (DLQ): {}", deadLetterQueue);
        }
    }

    /**
     * Retry logic: attempt up to maxRetries times before sending to DLQ
     */
    private void sendWithRetry(Sink sink, String data, String recordId) {
        int attempts = 0;
        while (attempts < maxRetries) {
            boolean success = sink.send(data, recordId);
            if (success) {
                metrics.recordSuccess(sink.getName());
                return;
            }
            attempts++;
            log.warn("Retry {}/{} for record {} on sink {}",
                attempts, maxRetries, recordId, sink.getName());

            try {
                Thread.sleep(100L * attempts); // Exponential backoff
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // All retries exhausted — send to Dead Letter Queue
        metrics.recordFailure(sink.getName());
        deadLetterQueue.add(recordId + "@" + sink.getName());
        log.error("DEAD LETTER: record {} failed all {} retries on sink {}",
            recordId, maxRetries, sink.getName());
    }
}