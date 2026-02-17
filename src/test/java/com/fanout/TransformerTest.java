package com.fanout;

import com.fanout.model.Record;
import com.fanout.transformation.*;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class TransformerTest {

    private final Record sampleRecord = new Record("1",
        Map.of("name", "Alice", "email", "alice@test.com", "department", "Engineering"));

    @Test
    void jsonTransformerProducesValidJson() {
        String result = new JsonTransformer().transform(sampleRecord);
        assertTrue(result.contains("Alice"));
        assertTrue(result.startsWith("{"));
        assertTrue(result.endsWith("}"));
    }

    @Test
    void xmlTransformerProducesValidXml() {
        String result = new XmlTransformer().transform(sampleRecord);
        assertTrue(result.contains("<?xml"));
        assertTrue(result.contains("<record id=\"1\">"));
        assertTrue(result.contains("<name>Alice</name>"));
    }

    @Test
    void protobufTransformerProducesProtoFormat() {
        String result = new ProtobufTransformer().transform(sampleRecord);
        assertTrue(result.startsWith("PROTO["));
        assertTrue(result.contains("id=1"));
    }

    @Test
    void avroTransformerProducesAvroFormat() {
        String result = new AvroTransformer().transform(sampleRecord);
        assertTrue(result.startsWith("AVRO:"));
        assertTrue(result.contains("employees_v1"));
    }

    @Test
    void xmlEscapesSpecialCharacters() {
        Record special = new Record("2",
            Map.of("name", "Alice & Bob <test>", "email", "test@test.com"));
        String result = new XmlTransformer().transform(special);
        assertTrue(result.contains("&amp;"));
        assertTrue(result.contains("&lt;"));
    }
}