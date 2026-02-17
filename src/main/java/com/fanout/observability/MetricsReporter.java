package com.fanout.observability;

import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class MetricsReporter {

    private final Map<String, AtomicLong> successCounts = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> failureCounts = new ConcurrentHashMap<>();
    private final AtomicLong totalProcessed = new AtomicLong(0);
    private long startTime;  // set when first record arrives, not at construction

    private final ScheduledExecutorService scheduler =
        Executors.newSingleThreadScheduledExecutor();

    // Track last snapshot for INTERVAL throughput (not total average)
    private final AtomicLong lastCount = new AtomicLong(0);
    private long lastReportTime = 0;

    public void registerSink(String sinkName) {
        successCounts.put(sinkName, new AtomicLong(0));
        failureCounts.put(sinkName, new AtomicLong(0));
    }

    public void recordSuccess(String sinkName) {
        // Start timer on FIRST record processed
        if (startTime == 0) {
            startTime = System.currentTimeMillis();
            lastReportTime = startTime;
        }
        successCounts.computeIfAbsent(sinkName, k -> new AtomicLong()).incrementAndGet();
        totalProcessed.incrementAndGet();
    }

    public void recordFailure(String sinkName) {
        failureCounts.computeIfAbsent(sinkName, k -> new AtomicLong()).incrementAndGet();
    }

    public void start(int intervalSeconds) {
        startTime = System.currentTimeMillis();
        lastReportTime = startTime;
        scheduler.scheduleAtFixedRate(
            this::printReport,
            intervalSeconds,
            intervalSeconds,
            TimeUnit.SECONDS
        );
    }

    public void stop() {
        scheduler.shutdown();
        printReport(); // Final report
    }

    private void printReport() {
        long now = System.currentTimeMillis();

        // Total elapsed since start
        long totalElapsedMs = now - startTime;
        long totalElapsedSec = totalElapsedMs / 1000;

        // Records in this interval only
        long currentTotal = totalProcessed.get();
        long intervalRecords = currentTotal - lastCount.get();
        long intervalMs = now - lastReportTime;

        // Throughput for THIS interval (more accurate)
        double intervalThroughput = intervalMs > 0
            ? (intervalRecords * 1000.0) / intervalMs
            : 0.0;

        // Overall average throughput
        double avgThroughput = totalElapsedMs > 0
            ? (currentTotal * 1000.0) / totalElapsedMs
            : 0.0;

        // Update snapshots
        lastCount.set(currentTotal);
        lastReportTime = now;

        System.out.println("\n+==================================================+");
        System.out.printf( "| METRICS REPORT @ %ds elapsed%n", totalElapsedSec);
        System.out.printf( "| Total Processed  : %d records%n", currentTotal);
        System.out.printf( "| Interval Speed   : %.1f records/sec%n", intervalThroughput);
        System.out.printf( "| Average Speed    : %.1f records/sec%n", avgThroughput);
        System.out.println("+==================================================+");

        successCounts.forEach((sink, count) -> {
            long failures = failureCounts
                .getOrDefault(sink, new AtomicLong()).get();
            System.out.printf("| %-20s  SUCCESS: %6d  FAILED: %6d%n",
                sink, count.get(), failures);
        });

        System.out.println("+==================================================+");
    }
}