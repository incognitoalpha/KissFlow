package com.ibpa.workflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.auth.entity.User;
import com.ibpa.auth.repository.UserRepository;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.event.WorkflowAdvancedEvent;
import com.ibpa.workflow.model.WorkflowEdge;
import com.ibpa.workflow.model.WorkflowGraph;
import com.ibpa.workflow.model.WorkflowNode;
import com.ibpa.workflow.repository.WorkflowDefinitionRepository;
import com.ibpa.workflow.repository.WorkflowInstanceRepository;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowEngineServiceTest {

    @Mock
    private WorkflowDefinitionRepository definitionRepository;

    @Mock
    private WorkflowInstanceRepository instanceRepository;

    @Mock
    private WorkflowTaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private WorkflowEngineService service;

    @Test
    void createDefinition_withValidData_savesDefinition() {
        User user = new User();
        user.setId(UUID.randomUUID());

        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(definitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        WorkflowDefinition result = service.createDefinition("Test", "Desc", "{}", user.getId());

        assertNotNull(result);
        assertEquals("Test", result.getName());
        verify(definitionRepository).save(any(WorkflowDefinition.class));
    }

    @Test
    void publishDefinition_setsPublished() {
        WorkflowDefinition def = new WorkflowDefinition();
        def.setId(UUID.randomUUID());

        when(definitionRepository.findById(any())).thenReturn(Optional.of(def));
        when(definitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        WorkflowDefinition result = service.publishDefinition(def.getId());

        assertTrue(result.getIsPublished());
        assertNotNull(result.getPublishedAt());
    }

    @Test
    void advance_withApproveAction_matchesApprovedEdgeAndRecordsActor() throws Exception {
        UUID instanceId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        WorkflowNode approval = new WorkflowNode();
        approval.setId("approval-1");
        approval.setType("approval");
        approval.setLabel("Approval");
        WorkflowNode end = new WorkflowNode();
        end.setId("end-1");
        end.setType("end");
        end.setLabel("Done");
        WorkflowEdge edge = new WorkflowEdge();
        edge.setSource("approval-1");
        edge.setTarget("end-1");
        edge.setCondition("approved");
        WorkflowGraph graph = new WorkflowGraph();
        graph.setNodes(List.of(approval, end));
        graph.setEdges(List.of(edge));

        WorkflowDefinition definition = new WorkflowDefinition();
        definition.setGraphJson("{}");
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);
        instance.setDefinition(definition);
        instance.setStatus(WorkflowInstance.Status.RUNNING);
        instance.setCurrentNodeId("approval-1");

        when(instanceRepository.findByIdForUpdate(instanceId)).thenReturn(Optional.of(instance));
        when(objectMapper.readValue("{}", WorkflowGraph.class)).thenReturn(graph);
        when(taskRepository.findByInstanceIdAndStatus(instanceId, WorkflowTask.Status.PENDING))
                .thenReturn(List.of());
        when(instanceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        WorkflowInstance result = service.advance(instanceId, "approve", "Looks good", actorId);

        assertEquals(WorkflowInstance.Status.COMPLETED, result.getStatus());
        assertEquals("end-1", result.getCurrentNodeId());
        ArgumentCaptor<WorkflowAdvancedEvent> eventCaptor = ArgumentCaptor.forClass(WorkflowAdvancedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertEquals(actorId, eventCaptor.getValue().getActorId());
        assertEquals("approve", eventCaptor.getValue().getAction());
    }

    @Test
    void listDefinitions_returnsDefinitionsNewestFirst() {
        WorkflowDefinition first = new WorkflowDefinition();
        first.setId(UUID.randomUUID());
        when(definitionRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(first));

        var result = service.listDefinitions();

        assertEquals(1, result.size());
        assertEquals(first.getId(), result.get(0).getId());
        verify(definitionRepository).findAllByOrderByCreatedAtDesc();
    }
}
