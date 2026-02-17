package com.fanout.sinks;

import com.google.common.util.concurrent.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Random;

public class GrpcSink implements Sink {

    private static final Logger log = LoggerFactory.getLogger(GrpcSink.class);
    private final RateLimiter rateLimiter;
    private final String endpoint;
    private final Random random = new Random();

    public GrpcSink(String endpoint, int ratePerSecond) {
        this.endpoint = endpoint;
        this.rateLimiter = RateLimiter.create(ratePerSecond);
    }

    @Override
    public boolean send(String data, String recordId) {
        rateLimiter.acquire();

        // Simulate gRPC unary call with 3% failure rate
        if (random.nextInt(100) < 3) {
            log.warn("[gRPC] Stream error for record {}", recordId);
            return false;
        }

        log.debug("[gRPC] Sent record {} → {}", recordId, endpoint);
        return true;
    }

    @Override
    public String getName() { return "gRPC"; }
}