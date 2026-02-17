package com.fanout.ingestion;

import com.fanout.model.Record;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Streams the CSV file ONE ROW AT A TIME.
 * Never loads the full file into memory — works for 100GB files!
 */
public class CsvFileReader {

    private final String filePath;

    public CsvFileReader(String filePath) {
        this.filePath = filePath;
    }

    /**
     * Reads each row and passes it to the consumer callback.
     * Memory usage stays constant regardless of file size.
     */
    public void stream(Consumer<Record> consumer) throws IOException {
        try (
            Reader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath),
                StandardCharsets.UTF_8), 8192);  // 8KB buffer only!
            CSVParser parser = CSVFormat.DEFAULT
                .withFirstRecordAsHeader()
                .withIgnoreEmptyLines()
                .withTrim()
                .parse(reader)
        ) {
            for (CSVRecord csvRecord : parser) {
                Map<String, String> fields = new HashMap<>();
                csvRecord.toMap().forEach(fields::put);

                String id = fields.getOrDefault("id",
                    String.valueOf(csvRecord.getRecordNumber()));

                consumer.accept(new Record(id, fields));
            }
        }
    }
}