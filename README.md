🚀 High-Throughput Fan-Out Engine
📌 Overview

This project implements a Distributed Data Fan-Out & Transformation Engine in Java 21.

The system reads records from a large CSV file and distributes them to multiple mock sinks in parallel while ensuring:

Streaming ingestion (no full file load into memory)

Backpressure handling

Dynamic rate limiting

Retry & resilience

Observability metrics

Zero data loss

This project simulates a production-grade backend data pipeline used in modern distributed systems.

🏗 Architecture
High-Level Flow
CSV File
   ↓
[CsvFileReader]
   ↓
BlockingQueue (Backpressure Buffer)
   ↓
[FanOutOrchestrator]
   ↓  (Parallel Execution via Virtual Threads)

┌────────────────────────────────────────────────────┐
↓               ↓              ↓              ↓
REST API      gRPC         Message Queue   Wide-Column DB
(JSON)     (Protobuf)        (XML)         (Avro/Map)
└────────────────────────────────────────────────────┘

⚙️ Setup & Run
1️⃣ Build Project
mvn clean compile

2️⃣ Run Application
mvn exec:java

3️⃣ Run with Limited Memory (Streaming Proof)
mvn exec:java -Dexec.args="" -Djava.opts="-Xmx512m"


This proves:

The entire file is NOT loaded into memory.

The application works even with small heap size.

Streaming architecture is correctly implemented.

🧠 Design Decisions
✅ Streaming & Memory Management

CSV file is read line-by-line using Apache Commons CSV.

No in-memory accumulation of full dataset.

System can conceptually process very large files (100GB+).

Memory footprint remains stable regardless of file size.

✅ Backpressure

Used:

LinkedBlockingQueue<>(queueCapacity)


Producer inserts records using queue.put() (blocking call).

If sinks are slow, the queue fills up.

Producer automatically blocks until space is available.

Prevents OutOfMemoryError.

Ensures stable system performance.

✅ Concurrency Model

Used Java 21 Virtual Threads:

Executors.newVirtualThreadPerTaskExecutor()


Advantages:

Lightweight threads.

Thousands of concurrent tasks possible.

No heavy OS thread overhead.

Scales linearly with CPU cores.

Each sink processes records in parallel.

✅ Transformation Layer (Strategy Pattern)

Each sink requires a different format:

REST → JSON

gRPC → Protobuf

Message Queue → XML

Wide-Column DB → Avro / Map

Each transformer implements a common interface:

Transformer<T>


This makes the system:

Extensible

Cleanly designed

Easy to maintain

Adding a new format requires only a new transformer class.

✅ Rate Limiting (Dynamic Throttling)

Implemented using:

Guava RateLimiter


Each sink has configurable rate limits:

REST → e.g., 50 req/sec

gRPC → configurable

MQ → configurable

DB → e.g., 1000 req/sec

This prevents overwhelming downstream systems.

✅ Retry & Dead Letter Queue (DLQ)

Each record gets up to 3 retries.

Exponential backoff:

100ms

200ms

300ms

If all retries fail:

Record is added to in-memory DLQ.

Guarantee:

Every record results in either:

Success

Failure (after retries)

No silent data loss.

✅ Observability

Every 5 seconds the system prints:

Total records processed

Throughput (records/sec)

Success count per sink

Failure count per sink

Example Output:

[Metrics - 5s]
Total Processed: 10
Throughput: 144 records/sec

REST   → Success: 10 | Failures: 0
gRPC   → Success: 10 | Failures: 0
MQ     → Success: 10 | Failures: 0
DB     → Success: 10 | Failures: 0


This simulates production-grade monitoring.

📂 Project Structure
src/
 ├── ingestion/
 ├── transformation/
 ├── sinks/
 ├── orchestrator/
 ├── config/
 ├── model/
 └── observability/

pom.xml
application.yaml
sample.csv

🧩 Design Patterns Used
Pattern	Purpose
Strategy Pattern	Different transformations per sink
Producer-Consumer	Ingestion → Distribution flow
Factory (Optional)	Sink creation
Executor-based concurrency	Parallel processing
🛡 Zero Data Loss Guarantee

For every record in the source file:

It is either successfully delivered

Or recorded as failed after retries

No record is ignored.

📌 Assumptions

Input file is well-formed CSV.

Sinks are mock implementations.

Network failures are simulated.

DLQ is in-memory (can be extended to persistent storage).

⚡ Scalability

The system scales based on:

Available CPU cores

Thread pool size

Queue capacity

Rate limits

Virtual threads allow high concurrency with minimal overhead.

🧪 Testing Strategy

Unit tests for transformers

Integration tests for orchestrator

Mockito used for mocking sinks

Verified streaming with limited heap (-Xmx512m)
