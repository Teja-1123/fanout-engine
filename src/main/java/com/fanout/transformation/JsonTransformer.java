package com.fanout.transformation;

import com.fanout.model.Record;
import com.fasterxml.jackson.databind.ObjectMapper;

public class JsonTransformer implements Transformer {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String transform(Record record) {
        try {
            return mapper.writeValueAsString(record.getFields());
        } catch (Exception e) {
            throw new RuntimeException("JSON transform failed", e);
        }
    }

    @Override
    public String getSinkName() { return "REST-API"; }
}