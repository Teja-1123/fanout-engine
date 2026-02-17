package com.fanout;

import com.fanout.config.AppConfig;
import com.fanout.ingestion.CsvFileReader;
import com.fanout.observability.MetricsReporter;
import com.fanout.orchestrator.FanOutOrchestrator;
import com.fanout.sinks.*;
import com.fanout.transformation.*;
import java.util.List;

public class App {

    public static void main(String[] args) throws Exception {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║   High-Throughput Fan-Out Engine v1.0    ║");
        System.out.println("╚══════════════════════════════════════════╝");

        // Load config
        AppConfig config = AppConfig.load();
        System.out.println("Source file : " + config.sourceFilePath);
        System.out.println("Thread pool : " + config.threadPoolSize);
        System.out.println("Queue size  : " + config.queueCapacity);

        // Ingestion
        CsvFileReader reader = new CsvFileReader(config.sourceFilePath);

        // Transformers
        List<Transformer> transformers = List.of(
            new JsonTransformer(),
            new ProtobufTransformer(),
            new XmlTransformer(),
            new AvroTransformer()
        );

        // Sinks
        List<Sink> sinks = List.of(
            new RestApiSink(config.rest.endpoint,         config.rest.rateLimit),
            new GrpcSink(config.grpc.endpoint,            config.grpc.rateLimit),
            new MessageQueueSink(config.messageQueue.topic, config.messageQueue.rateLimit),
            new WideColumnDbSink(config.wideColumnDb.table, config.wideColumnDb.rateLimit)
        );

        // Metrics
        MetricsReporter metrics = new MetricsReporter();

        // Run
        FanOutOrchestrator orchestrator = new FanOutOrchestrator(
            reader, sinks, transformers, metrics,
            config.rest.maxRetries,
            config.queueCapacity,
            config.threadPoolSize
        );

        orchestrator.run();
    }
}