package com.fanout.transformation;

import com.fanout.model.Record;

/**
 * Strategy Pattern: Each sink has its own Transformer implementation.
 * Adding a new sink = adding a new Transformer, nothing else changes.
 */
public interface Transformer {
    String transform(Record record);
    String getSinkName();
}