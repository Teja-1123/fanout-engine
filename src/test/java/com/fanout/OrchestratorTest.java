package com.fanout;

import com.fanout.ingestion.CsvFileReader;
import com.fanout.model.Record;
import com.fanout.observability.MetricsReporter;
import com.fanout.orchestrator.FanOutOrchestrator;
import com.fanout.sinks.Sink;
import com.fanout.transformation.JsonTransformer;
import com.fanout.transformation.Transformer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrchestratorTest {

    @Mock
    CsvFileReader mockReader;

    @Mock
    Sink mockSink;

    @Test
    void orchestratorSendsEachRecordToAllSinks() throws Exception {
        // Arrange
        when(mockSink.getName()).thenReturn("MOCK-SINK");
        when(mockSink.send(anyString(), anyString())).thenReturn(true);

        doAnswer(inv -> {
            Consumer<Record> consumer = inv.getArgument(0);
            consumer.accept(new Record("1", Map.of("name", "Alice")));
            consumer.accept(new Record("2", Map.of("name", "Bob")));
            return null;
        }).when(mockReader).stream(any());

        MetricsReporter metrics = new MetricsReporter();
        List<Sink> sinks = List.of(mockSink);
        List<Transformer> transformers = List.of(new JsonTransformer());

        FanOutOrchestrator orchestrator = new FanOutOrchestrator(
            mockReader, sinks, transformers, metrics,
            3, 100, 4
        );

        // Act
        orchestrator.run();

        // Assert: each record sent to sink at least once (retries may add more)
        verify(mockSink, atLeast(2)).send(anyString(), anyString());
    }

    @Test
    void orchestratorRetriesOnFailure() throws Exception {
        when(mockSink.getName()).thenReturn("MOCK-SINK");
        // Fail first 2 attempts, succeed on 3rd
        when(mockSink.send(anyString(), anyString()))
            .thenReturn(false)
            .thenReturn(false)
            .thenReturn(true);

        doAnswer(inv -> {
            Consumer<Record> consumer = inv.getArgument(0);
            consumer.accept(new Record("1", Map.of("name", "Alice")));
            return null;
        }).when(mockReader).stream(any());

        MetricsReporter metrics = new MetricsReporter();
        FanOutOrchestrator orchestrator = new FanOutOrchestrator(
            mockReader, List.of(mockSink), List.of(new JsonTransformer()),
            metrics, 3, 100, 4
        );

        orchestrator.run();

        // Should have been called 3 times (2 failures + 1 success)
        verify(mockSink, times(3)).send(anyString(), anyString());
    }
}