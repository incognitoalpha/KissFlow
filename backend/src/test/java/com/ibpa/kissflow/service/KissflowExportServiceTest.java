package com.ibpa.kissflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.kissflow.client.KissflowClient;
import com.ibpa.kissflow.dto.KissflowWorkflowRequest;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.repository.WorkflowDefinitionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KissflowExportServiceTest {

    @Mock
    private WorkflowDefinitionRepository workflowRepo;

    @Mock
    private KissflowClient kissflowClient;

    private final ObjectMapper objectMapper = new ObjectMapper(); // ponytail: real instance, not mock

    private KissflowExportService exportService;

    @BeforeEach
    void setUp() {
        exportService = new KissflowExportService(workflowRepo, kissflowClient, objectMapper);
    }

    @Test
    void exportWorkflow_withValidWorkflow_exportsSuccessfully() throws Exception {
        UUID workflowId = UUID.randomUUID();

        WorkflowDefinition workflow = new WorkflowDefinition();
        workflow.setId(workflowId);
        workflow.setName("Test Workflow");
        workflow.setDescription("Test Description");
        workflow.setGraphJson("{\"nodes\":[{\"id\":\"1\",\"type\":\"start\",\"data\":{\"label\":\"Start\"}}],\"edges\":[]}");

        when(workflowRepo.findById(workflowId)).thenReturn(Optional.of(workflow));

        exportService.exportWorkflow(workflowId);

        verify(kissflowClient).exportWorkflow(any(KissflowWorkflowRequest.class));
    }

    @Test
    void exportWorkflow_withNonExistentWorkflow_throwsException() {
        UUID workflowId = UUID.randomUUID();
        when(workflowRepo.findById(workflowId)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> exportService.exportWorkflow(workflowId));
        verify(kissflowClient, never()).exportWorkflow(any());
    }

    @Test
    void exportWorkflow_transformsNodesAndEdgesCorrectly() throws Exception {
        UUID workflowId = UUID.randomUUID();

        WorkflowDefinition workflow = new WorkflowDefinition();
        workflow.setId(workflowId);
        workflow.setName("Multi-Node Workflow");
        workflow.setDescription("Test");
        workflow.setGraphJson("{\"nodes\":[" +
                "{\"id\":\"start\",\"type\":\"start\",\"data\":{\"label\":\"Begin\"}}," +
                "{\"id\":\"task1\",\"type\":\"task\",\"data\":{\"label\":\"Task 1\"}}" +
                "],\"edges\":[" +
                "{\"source\":\"start\",\"target\":\"task1\"}" +
                "]}");

        when(workflowRepo.findById(workflowId)).thenReturn(Optional.of(workflow));

        exportService.exportWorkflow(workflowId);

        ArgumentCaptor<KissflowWorkflowRequest> captor = ArgumentCaptor.forClass(KissflowWorkflowRequest.class);
        verify(kissflowClient).exportWorkflow(captor.capture());

        KissflowWorkflowRequest request = captor.getValue();
        assertEquals("Multi-Node Workflow", request.getName());
        assertEquals(2, request.getNodes().size());
        assertEquals(1, request.getEdges().size());
        assertEquals("start", request.getEdges().get(0).getSource());
        assertEquals("task1", request.getEdges().get(0).getTarget());
    }
}
