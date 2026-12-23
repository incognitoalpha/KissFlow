package com.ibpa.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.ai.client.OpenAIClient;
import com.ibpa.common.exception.UnprocessableEntityException;
import com.ibpa.workflow.model.WorkflowEdge;
import com.ibpa.workflow.model.WorkflowGraph;
import com.ibpa.workflow.model.WorkflowNode;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class WorkflowGenerationService {

    private final OpenAIClient openAIClient;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;
    private final Timer generationTimer;

    public WorkflowGenerationService(
            OpenAIClient openAIClient,
            ObjectMapper objectMapper,
            MeterRegistry meterRegistry) {
        this.openAIClient = openAIClient;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
        this.generationTimer = Timer.builder("ai.workflow.generation")
                .description("Time to generate workflow from AI")
                .register(meterRegistry);
    }

    private static final Set<String> ALLOWED_TYPES = Set.of("start", "task", "approval", "decision", "end");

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
        String failureMetric = "ai.workflow.generation.failures";

        try {
            String response = openAIClient.complete(SYSTEM_PROMPT, userPrompt);
            ValidationResult firstAttempt = parseAndValidate(response);

            if (firstAttempt.graph() == null) {
                meterRegistry.counter("ai.workflow.generation.retries").increment();
                String retryPrompt = userPrompt
                        + "\n\nPrevious response was invalid: " + firstAttempt.error()
                        + ". Return valid JSON matching the schema exactly.";
                response = openAIClient.complete(SYSTEM_PROMPT, retryPrompt);
                ValidationResult secondAttempt = parseAndValidate(response);

                if (secondAttempt.graph() == null) {
                    meterRegistry.counter(failureMetric).increment();
                    throw new UnprocessableEntityException("AI failed to generate valid workflow: " + secondAttempt.error());
                }

                return secondAttempt.graph();
            }

            return firstAttempt.graph();
        } finally {
            sample.stop(generationTimer);
        }
    }

    private ValidationResult parseAndValidate(String json) {
        WorkflowGraph graph;
        try {
            graph = objectMapper.readValue(json, WorkflowGraph.class);
        } catch (Exception e) {
            return new ValidationResult(null, "response is not valid JSON");
        }

        if (graph.getNodes() == null || graph.getNodes().isEmpty()) {
            return new ValidationResult(null, "nodes must not be empty");
        }
        if (graph.getEdges() == null) {
            return new ValidationResult(null, "edges must be present");
        }

        Set<String> nodeIds = new HashSet<>();
        for (WorkflowNode node : graph.getNodes()) {
            if (node.getId() == null || node.getId().isBlank()) {
                return new ValidationResult(null, "every node needs a non-blank id");
            }
            if (!nodeIds.add(node.getId())) {
                return new ValidationResult(null, "duplicate node id: " + node.getId());
            }
            if (node.getType() == null || !ALLOWED_TYPES.contains(node.getType())) {
                return new ValidationResult(null, "invalid node type: " + node.getType());
            }
        }

        long startCount = graph.getNodes().stream().filter(n -> "start".equals(n.getType())).count();
        if (startCount != 1) {
            return new ValidationResult(null, "exactly one start node is required");
        }
        if (graph.getNodes().stream().noneMatch(n -> "end".equals(n.getType()))) {
            return new ValidationResult(null, "at least one end node is required");
        }

        for (WorkflowEdge edge : graph.getEdges()) {
            if (edge.getSource() == null || edge.getTarget() == null) {
                return new ValidationResult(null, "every edge needs source and target");
            }
            if (!nodeIds.contains(edge.getSource()) || !nodeIds.contains(edge.getTarget())) {
                return new ValidationResult(null, "edge references an unknown node");
            }
        }

        String startId = graph.getNodes().stream()
                .filter(n -> "start".equals(n.getType()))
                .findFirst()
                .map(WorkflowNode::getId)
                .orElseThrow();
        Set<String> reachable = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(startId);
        while (!queue.isEmpty()) {
            String current = queue.remove();
            if (!reachable.add(current)) continue;
            for (WorkflowEdge edge : graph.getEdges()) {
                if (current.equals(edge.getSource()) && !reachable.contains(edge.getTarget())) {
                    queue.add(edge.getTarget());
                }
            }
        }
        if (reachable.size() != nodeIds.size()) {
            List<String> unreachable = nodeIds.stream()
                    .filter(id -> !reachable.contains(id))
                    .sorted()
                    .collect(Collectors.toList());
            return new ValidationResult(null, "unreachable nodes: " + String.join(", ", unreachable));
        }

        return new ValidationResult(graph, null);
    }

    private record ValidationResult(WorkflowGraph graph, String error) {}
}
