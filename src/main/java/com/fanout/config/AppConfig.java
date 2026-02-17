package com.fanout.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.InputStream;
import java.util.Map;

public class AppConfig {

    public String sourceFilePath;
    public String sourceFormat;

    public SinkConfig rest;
    public SinkConfig grpc;
    public SinkConfig messageQueue;
    public SinkConfig wideColumnDb;

    public int threadPoolSize;
    public int queueCapacity;
    public int metricsIntervalSeconds;

    public static class SinkConfig {
        public boolean enabled;
        public String endpoint;
        public String topic;
        public String table;
        public int rateLimit;
        public int maxRetries;
    }

    public static AppConfig load() {
        try {
            ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
            InputStream is = AppConfig.class
                .getClassLoader()
                .getResourceAsStream("application.yaml");

            if (is == null) {
                throw new RuntimeException("application.yaml not found in resources!");
            }

            Map<String, Object> yaml = mapper.readValue(is, Map.class);

            AppConfig config = new AppConfig();

            // Source
            Map<String, Object> source = (Map<String, Object>) yaml.get("source");
            config.sourceFilePath = (String) source.get("filePath");
            config.sourceFormat   = (String) source.get("format");

            // Sinks
            Map<String, Object> sinks = (Map<String, Object>) yaml.get("sinks");
            config.rest         = parseSink((Map<String, Object>) sinks.get("rest"));
            config.grpc         = parseSink((Map<String, Object>) sinks.get("grpc"));
            config.messageQueue = parseSink((Map<String, Object>) sinks.get("messageQueue"));
            config.wideColumnDb = parseSink((Map<String, Object>) sinks.get("wideColumnDb"));

            // Orchestrator — fix: read fields directly into config
            Map<String, Object> orch = (Map<String, Object>) yaml.get("orchestrator");
            config.threadPoolSize         = (int) orch.get("threadPoolSize");
            config.queueCapacity          = (int) orch.get("queueCapacity");
            config.metricsIntervalSeconds = (int) orch.get("metricsIntervalSeconds");

            return config;

        } catch (Exception e) {
            throw new RuntimeException("Failed to load config: " + e.getMessage(), e);
        }
    }

    private static SinkConfig parseSink(Map<String, Object> map) {
        SinkConfig s    = new SinkConfig();
        s.enabled    = (boolean) map.getOrDefault("enabled", true);
        s.endpoint   = (String)  map.getOrDefault("endpoint", "");
        s.topic      = (String)  map.getOrDefault("topic", "");
        s.table      = (String)  map.getOrDefault("table", "");
        s.rateLimit  = (int)     map.getOrDefault("rateLimit", 100);
        s.maxRetries = (int)     map.getOrDefault("maxRetries", 3);
        return s;
    }
}