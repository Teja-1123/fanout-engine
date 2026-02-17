package com.fanout.sinks;

import com.google.common.util.concurrent.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Random;

public class WideColumnDbSink implements Sink {

    private static final Logger log = LoggerFactory.getLogger(WideColumnDbSink.class);
    private final RateLimiter rateLimiter;
    private final String table;
    private final Random random = new Random();

    public WideColumnDbSink(String table, int ratePerSecond) {
        this.table = table;
        this.rateLimiter = RateLimiter.create(ratePerSecond);
    }

    @Override
    public boolean send(String data, String recordId) {
        rateLimiter.acquire();

        // Simulate async Cassandra UPSERT with 1% failure
        if (random.nextInt(100) < 1) {
            log.warn("[DB] UPSERT failed for record {} on table {}", recordId, table);
            return false;
        }

        log.debug("[DB] UPSERT record {} → table:{}", recordId, table);
        return true;
    }

    @Override
    public String getName() { return "WIDE-COLUMN-DB"; }
}