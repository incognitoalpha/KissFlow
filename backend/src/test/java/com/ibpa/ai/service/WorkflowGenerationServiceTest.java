package com.ibpa.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.ai.client.OpenAIClient;
import com.ibpa.common.exception.UnprocessableEntityException;
import com.ibpa.workflow.model.WorkflowGraph;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowGenerationServiceTest {

    @Mock
    private OpenAIClient openAIClient;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MeterRegistry meterRegistry = new SimpleMeterRegistry();

    private WorkflowGenerationService service;

    @Test
    void generate_withValidResponse_returnsGraph() {
        service = new WorkflowGenerationService(openAIClient, objectMapper, meterRegistry);

        String validJson = """
                {
                  "nodes": [
                    {"id": "start-1", "type": "start", "label": "Start"},
                    {"id": "end-1", "type": "end", "label": "End"}
                  ],
                  "edges": [
                    {"source": "start-1", "target": "end-1"}
                  ]
                }
                """;

        when(openAIClient.complete(anyString(), anyString())).thenReturn(validJson);

        WorkflowGraph result = service.generate("test prompt");

        assertNotNull(result);
        assertEquals(2, result.getNodes().size());
        assertTrue(result.getNodes().stream().anyMatch(n -> "start".equals(n.getType())));
    }

    @Test
    void generate_withInvalidResponseTwice_throwsException() {
        service = new WorkflowGenerationService(openAIClient, objectMapper, meterRegistry);

        when(openAIClient.complete(anyString(), anyString())).thenReturn("invalid json");

        assertThrows(UnprocessableEntityException.class, () -> service.generate("test prompt"));
        assertEquals(1, meterRegistry.counter("ai.workflow.generation.failures").count());
        assertEquals(1, meterRegistry.counter("ai.workflow.generation.retries").count());
    }

    @Test
    void generate_withGraphMissingReachableEnd_retriesAndSucceeds() {
        service = new WorkflowGenerationService(openAIClient, objectMapper, meterRegistry);

        String unreachableJson = """
                {
                  "nodes": [
                    {"id": "start-1", "type": "start", "label": "Start"},
                    {"id": "end-1", "type": "end", "label": "End"},
                    {"id": "orphan", "type": "task", "label": "Unreachable"}
                  ],
                  "edges": [
                    {"source": "start-1", "target": "end-1"}
                  ]
                }
                """;
        String validJson = """
                {
                  "nodes": [
                    {"id": "start-1", "type": "start", "label": "Start"},
                    {"id": "end-1", "type": "end", "label": "End"}
                  ],
                  "edges": [
                    {"source": "start-1", "target": "end-1"}
                  ]
                }
                """;

        when(openAIClient.complete(anyString(), anyString()))
                .thenReturn(unreachableJson)
                .thenReturn(validJson);

        WorkflowGraph result = service.generate("test prompt");

        assertEquals(2, result.getNodes().size());
        assertEquals(1, meterRegistry.counter("ai.workflow.generation.retries").count());
    }
}
