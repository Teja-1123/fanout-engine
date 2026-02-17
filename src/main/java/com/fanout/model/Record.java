package com.fanout.model;


import java.util.Map;
import java.util.HashMap;

public class Record {
    private String id;
    private Map<String, String> fields;

    public Record(String id, Map<String, String> fields) {
        this.id = id;
        this.fields = new HashMap<>(fields);
    }

    public String getId() { return id; }
    public Map<String, String> getFields() { return fields; }
    public String getField(String key) { return fields.getOrDefault(key, ""); }

    @Override
    public String toString() {
        return "Record{id='" + id + "', fields=" + fields + "}";
    }
}
