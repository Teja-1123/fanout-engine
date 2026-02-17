# 🚀 High-Throughput Fan-Out Engine

![Java](https://img.shields.io/badge/Java-21-blue)
![Maven](https://img.shields.io/badge/Build-Maven-orange)
![Concurrency](https://img.shields.io/badge/Concurrency-Virtual%20Threads-green)
![Status](https://img.shields.io/badge/Project-Completed-brightgreen)

---

## 📌 Overview

This project implements a **Distributed Data Fan-Out & Transformation Engine** in **Java 21**.

The system reads records from a large CSV file and distributes them to multiple mock sinks in parallel while ensuring:

- ✅ Streaming ingestion (no full file load into memory)
- ✅ Backpressure handling
- ✅ Dynamic rate limiting
- ✅ Retry & resilience
- ✅ Observability metrics
- ✅ Zero data loss

This project simulates a **production-grade backend data pipeline** used in modern distributed systems.

---

## 🏗 Architecture

### 🔹 High-Level Flow

```
CSV File
   ↓
CsvFileReader (Streaming)
   ↓
BlockingQueue (Backpressure Buffer)
   ↓
FanOutOrchestrator (Virtual Threads)
   ↓
Parallel Distribution to Sinks
```

### 🔹 Supported Sinks

- 🌐 REST API → JSON
- ⚡ gRPC → Protobuf
- 📩 Message Queue → XML
- 🗄 Wide-Column Database → Avro / Map

---

## ⚙️ Setup & Run

### 1️⃣ Build Project

```bash
mvn clean compile
```

### 2️⃣ Run Application

```bash
mvn exec:java
```

### 3️⃣ Run with Limited Memory (Streaming Proof)

```bash
mvn exec:java -Dexec.args="" -Djava.opts="-Xmx512m"
```

This confirms:
- The entire file is NOT loaded into memory.
- The application works even with a small heap.
- Streaming architecture is correctly implemented.

---

## 🧠 Design Decisions

### 🔹 Streaming & Memory Management

- File is processed **line-by-line**.
- No in-memory accumulation of entire dataset.
- Suitable for very large files (100GB+ conceptually).
- Stable memory footprint.

---

### 🔹 Backpressure

Implemented using:

```java
LinkedBlockingQueue<>(queueCapacity);
```

- Producer blocks when queue is full.
- Automatically slows ingestion if sinks are slow.
- Prevents OutOfMemoryError.
- Ensures stable system performance.

---

### 🔹 Concurrency Model

Using Java 21 Virtual Threads:

```java
Executors.newVirtualThreadPerTaskExecutor();
```

Benefits:
- Lightweight threads
- Thousands of concurrent tasks
- Minimal OS overhead
- Linear scalability

Each sink runs in parallel.

---

### 🔹 Transformation Layer (Strategy Pattern)

Each sink requires different formats:

- REST → JSON
- gRPC → Protobuf
- MQ → XML
- DB → Avro / Map

Implemented via a `Transformer` interface.

✔ Easy to extend  
✔ Clean separation of logic  
✔ No orchestrator modification needed  

---

### 🔹 Rate Limiting

Implemented using **Guava RateLimiter**.

Each sink has independent configurable rate limits.

Prevents overwhelming downstream services.

---

### 🔹 Retry & Dead Letter Queue (DLQ)

- Maximum 3 retries per record.
- Exponential backoff strategy.
- Failed records stored in Dead Letter Queue.
- No silent data loss.

---

### 🔹 Observability

Every 5 seconds the system prints:

- Total records processed
- Throughput (records/sec)
- Success count per sink
- Failure count per sink

Example:

```
[Metrics - 5s]
Total Processed: 1,200
Throughput: 240 records/sec

REST → Success: 1180 | Failures: 20
gRPC → Success: 1195 | Failures: 5
MQ   → Success: 1200 | Failures: 0
DB   → Success: 1198 | Failures: 2
```

---

## 📂 Project Structure

```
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
README.md
```

---

## 🛡 Zero Data Loss Guarantee

Every record results in:

- ✅ Success
OR
- ❌ Failure (after retries, captured in DLQ)

No record is ignored or silently dropped.

---

## ⚡ Scalability

The system scales based on:

- CPU cores
- Thread pool size
- Queue capacity
- Rate limits

Virtual threads enable high concurrency without heavy OS threads.

---

## 🧪 Testing Strategy

- Unit tests for transformers
- Integration tests for orchestrator
- Mockito for mocking sinks
- Verified streaming using limited heap

---

## 🔮 Future Improvements

- Persistent Dead Letter Queue
- Real REST/gRPC integrations
- Kafka-based distribution
- Prometheus metrics
- Docker containerization
- Horizontal scaling

---

## 🎯 Key Highlights

- 🚀 Streaming architecture
- 🧵 Virtual thread concurrency
- 🛡 Backpressure-safe design
- 🔄 Retry & resilience
- 📊 Production-style metrics
- 🧩 Extensible architecture

---

**Built to demonstrate scalable, resilient backend engineering principles.**
