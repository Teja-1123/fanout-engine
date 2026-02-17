package com.fanout.transformation;

import com.fanout.model.Record;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;

/**
 * Simulates Avro/CQL Map format for Cassandra-like DBs.
 * Produces a flat map representation suitable for column-family upserts.
 */
public class AvroTransformer implements Transformer {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String transform(Record record) {
        try {
            Map<String, Object> avroMap = new HashMap<>();
            avroMap.put("schema", "employees_v1");
            avroMap.put("partition_key", record.getId());
            avroMap.put("columns", record.getFields());
            avroMap.put("timestamp", System.currentTimeMillis());
            return "AVRO:" + mapper.writeValueAsString(avroMap);
        } catch (Exception e) {
            throw new RuntimeException("Avro transform failed", e);
        }
    }

    @Override
    public String getSinkName() { return "WIDE-COLUMN-DB"; }
}