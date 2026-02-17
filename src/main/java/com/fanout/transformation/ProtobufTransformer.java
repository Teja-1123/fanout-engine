package com.fanout.transformation;

import com.fanout.model.Record;

/**
 * Simulates Protobuf serialization.
 * In production you'd use protoc-generated classes.
 * Here we simulate the binary format as a readable string.
 */
public class ProtobufTransformer implements Transformer {

    @Override
    public String transform(Record record) {
        // Simulate protobuf-like key:value binary encoding
        StringBuilder proto = new StringBuilder();
        proto.append("PROTO[id=").append(record.getId());
        record.getFields().forEach((k, v) ->
            proto.append("|").append(k).append("=").append(v)
        );
        proto.append("]");
        return proto.toString();
    }

    @Override
    public String getSinkName() { return "gRPC"; }
}