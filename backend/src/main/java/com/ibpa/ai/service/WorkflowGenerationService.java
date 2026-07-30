package com.ibpa.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.ai.client.OpenAIClient;
import com.ibpa.common.exception.UnprocessableEntityException;
import com.ibpa.workflow.model.WorkflowGraph;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorkflowGenerationService {

    private final OpenAIClient openAIClient;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;

    private static final String SYSTEM_PROMPT = """
            Convert a business process description into a JSON workflow graph.
            Return ONLY valid JSON matching this schema:
            {
              "nodes": [{"id": "string", "type": "start"|"task"|"approval"|"decision"|"end", "label": "string"}],
              "edges": [{"source": "string", "target": "string", "condition": "string|null"}]
            }
            Rules:
            - Exactly one "start" node
            - At least one "end" node
            - Every node reachable from start
            - No markdown, no prose, just JSON
            """;

    public WorkflowGraph generate(String userPrompt) {
        Timer.Sample sample = Timer.start(meterRegistry);

        try {
            String response = openAIClient.complete(SYSTEM_PROMPT, userPrompt);
            WorkflowGraph graph = parseAndValidate(response);

            if (graph == null) {
                String retryPrompt = userPrompt + "\n\nPrevious attempt was invalid. Return valid JSON only.";
                response = openAIClient.complete(SYSTEM_PROMPT, retryPrompt);
                graph = parseAndValidate(response);
            }

            if (graph == null) {
                throw new UnprocessableEntityException("AI failed to generate valid workflow");
            }

            return graph;
        } finally {
            sample.stop(Timer.builder("ai.workflow.generation")
                    .description("Time to generate workflow from AI")
                    .register(meterRegistry));
        }
    }

    private WorkflowGraph parseAndValidate(String json) {
        try {
            WorkflowGraph graph = objectMapper.readValue(json, WorkflowGraph.class);
            if (graph.getNodes() == null || graph.getEdges() == null) return null;

            boolean hasStart = graph.getNodes().stream().anyMatch(n -> "start".equals(n.getType()));
            boolean hasEnd = graph.getNodes().stream().anyMatch(n -> "end".equals(n.getType()));

            return (hasStart && hasEnd) ? graph : null;
        } catch (Exception e) {
            return null;
        }
    }
}
