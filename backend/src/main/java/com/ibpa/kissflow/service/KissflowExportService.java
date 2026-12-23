package com.ibpa.kissflow.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.common.exception.NotFoundException;
import com.ibpa.kissflow.client.KissflowClient;
import com.ibpa.kissflow.dto.KissflowWorkflowRequest;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.repository.WorkflowDefinitionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class KissflowExportService {

    private final WorkflowDefinitionRepository workflowRepo;
    private final KissflowClient kissflowClient;
    private final ObjectMapper objectMapper;

    public void exportWorkflow(UUID workflowId) {
        WorkflowDefinition workflow = workflowRepo.findById(workflowId)
                .orElseThrow(() -> new NotFoundException("Workflow not found: " + workflowId));

        KissflowWorkflowRequest request = transformToKissflowFormat(workflow);
        kissflowClient.exportWorkflow(request);
    }

    private KissflowWorkflowRequest transformToKissflowFormat(WorkflowDefinition workflow) {
        try {
            JsonNode graphJson = objectMapper.readTree(workflow.getGraphJson());

            List<KissflowWorkflowRequest.KissflowNode> nodes = new ArrayList<>();
            JsonNode nodesArray = graphJson.get("nodes");
            if (nodesArray != null && nodesArray.isArray()) {
                nodesArray.forEach(node -> {
                    nodes.add(KissflowWorkflowRequest.KissflowNode.builder()
                            .id(node.get("id").asText())
                            .type(node.has("type") ? node.get("type").asText() : "task")
                            .label(node.has("data") && node.get("data").has("label")
                                    ? node.get("data").get("label").asText()
                                    : node.get("id").asText())
                            .build());
                });
            }

            List<KissflowWorkflowRequest.KissflowEdge> edges = new ArrayList<>();
            JsonNode edgesArray = graphJson.get("edges");
            if (edgesArray != null && edgesArray.isArray()) {
                edgesArray.forEach(edge -> {
                    edges.add(KissflowWorkflowRequest.KissflowEdge.builder()
                            .source(edge.get("source").asText())
                            .target(edge.get("target").asText())
                            .build());
                });
            }

            return KissflowWorkflowRequest.builder()
                    .name(workflow.getName())
                    .description(workflow.getDescription())
                    .nodes(nodes)
                    .edges(edges)
                    .build();

        } catch (Exception e) {
            log.error("Failed to transform workflow to Kissflow format", e);
            throw new RuntimeException("Failed to transform workflow", e);
        }
    }
}
