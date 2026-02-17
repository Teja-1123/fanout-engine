# High-Throughput Fan-Out Engine

## Architecture
CSV File → [CsvFileReader] → BlockingQueue → [FanOutOrchestrator]
                                                    ↓ parallel fan-out
                                    ┌───────────────────────────────┐
                                    ↓           ↓          ↓        ↓
                              REST API       gRPC        MQ     Wide-Col DB
                           (JSON)       (Protobuf)    (XML)    (Avro/Map)

## Setup & Run
```bash
mvn compile
mvn exec:java
```

Run with limited memory (proves streaming works):
```bash
mvn exec:java -Dexec.args="" -Djava.opts="-Xmx512m"
```

## Design Decisions

### Backpressure
Used `LinkedBlockingQueue` with fixed capacity. The producer's `queue.put()`
blocks when the queue is full, preventing OOM for large files.

### Concurrency Model
Java 21 Virtual Threads via `Executors.newVirtualThreadPerTaskExecutor()`.
Virtual threads are lightweight — we can have thousands without OS thread overhead.

### Retry & DLQ
Each sink gets 3 retries with exponential backoff (100ms, 200ms, 300ms).
After all retries fail, the record goes to an in-memory Dead Letter Queue.

### Extensibility
Adding a 5th sink (Elasticsearch) requires only:
1. New `ElasticsearchSink implements Sink`
2. New `ElasticsearchTransformer implements Transformer`
3. Add both to the lists in `App.java`
The orchestrator core is never modified.
