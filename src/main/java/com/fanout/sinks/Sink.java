package com.fanout.sinks;

/**
 * All sinks implement this interface.
 * To add a 5th sink (Elasticsearch), just implement this — nothing else changes!
 */
public interface Sink {
    /**
     * Send transformed data to the sink.
     * Returns true on success, false on failure.
     */
    boolean send(String transformedData, String recordId);

    String getName();
}