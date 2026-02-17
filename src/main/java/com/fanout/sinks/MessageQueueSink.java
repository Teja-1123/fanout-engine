package com.fanout.sinks;

import com.google.common.util.concurrent.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Random;

public class MessageQueueSink implements Sink {

    private static final Logger log = LoggerFactory.getLogger(MessageQueueSink.class);
    private final RateLimiter rateLimiter;
    private final String topic;
    private final Random random = new Random();

    public MessageQueueSink(String topic, int ratePerSecond) {
        this.topic = topic;
        this.rateLimiter = RateLimiter.create(ratePerSecond);
    }

    @Override
    public boolean send(String data, String recordId) {
        rateLimiter.acquire();

        // Simulate Kafka publish with 2% failure
        if (random.nextInt(100) < 2) {
            log.warn("[MQ] Publish failed for record {} on topic {}", recordId, topic);
            return false;
        }

        log.debug("[MQ] Published record {} → topic:{}", recordId, topic);
        return true;
    }

    @Override
    public String getName() { return "MESSAGE-QUEUE"; }
}