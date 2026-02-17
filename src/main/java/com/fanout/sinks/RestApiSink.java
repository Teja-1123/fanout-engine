package com.fanout.sinks;

import com.google.common.util.concurrent.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Random;

public class RestApiSink implements Sink {

    private static final Logger log = LoggerFactory.getLogger(RestApiSink.class);
    private final RateLimiter rateLimiter;
    private final String endpoint;
    private final Random random = new Random();

    public RestApiSink(String endpoint, int ratePerSecond) {
        this.endpoint = endpoint;
        this.rateLimiter = RateLimiter.create(ratePerSecond);
    }

    @Override
    public boolean send(String data, String recordId) {
        // Throttle: blocks until our rate allows it
        rateLimiter.acquire();

        // Simulate HTTP POST with 5% random failure rate
        if (random.nextInt(100) < 5) {
            log.warn("[REST] Failed to POST record {} to {}", recordId, endpoint);
            return false;
        }

        log.debug("[REST] POST record {} → {}", recordId, endpoint);
        return true;
    }

    @Override
    public String getName() { return "REST-API"; }
}