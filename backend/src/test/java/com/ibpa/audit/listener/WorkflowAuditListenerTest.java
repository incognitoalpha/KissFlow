package com.ibpa.audit.listener;

import com.ibpa.audit.service.AuditService;
import com.ibpa.workflow.event.WorkflowAdvancedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class WorkflowAuditListenerTest {

    @Mock
    private AuditService auditService;

    @InjectMocks
    private WorkflowAuditListener workflowAuditListener;

    @Test
    void onWorkflowAdvanced_logsAuditEvent() {
        UUID instanceId = UUID.randomUUID();
        String fromNodeId = "start";
        String toNodeId = "task-1";
        String action = "approve";
        String comment = "Looks good";

        WorkflowAdvancedEvent event = new WorkflowAdvancedEvent(
            this, instanceId, fromNodeId, toNodeId, action, comment
        );

        workflowAuditListener.onWorkflowAdvanced(event);

        ArgumentCaptor<UUID> actorCaptor = ArgumentCaptor.forClass(UUID.class);
        ArgumentCaptor<String> actionCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> entityTypeCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<UUID> entityIdCaptor = ArgumentCaptor.forClass(UUID.class);
        ArgumentCaptor<Map<String, Object>> metadataCaptor = ArgumentCaptor.forClass(Map.class);

        verify(auditService).log(
            actorCaptor.capture(),
            actionCaptor.capture(),
            entityTypeCaptor.capture(),
            entityIdCaptor.capture(),
            metadataCaptor.capture()
        );

        assertNull(actorCaptor.getValue()); // ponytail: actor tracking not yet wired
        assertEquals("WORKFLOW_ADVANCED", actionCaptor.getValue());
        assertEquals("WorkflowInstance", entityTypeCaptor.getValue());
        assertEquals(instanceId, entityIdCaptor.getValue());

        Map<String, Object> metadata = metadataCaptor.getValue();
        assertEquals(fromNodeId, metadata.get("fromNode"));
        assertEquals(toNodeId, metadata.get("toNode"));
        assertEquals(action, metadata.get("action"));
        assertEquals(comment, metadata.get("comment"));
    }

    @Test
    void onWorkflowAdvanced_withActor_logsActorId() {
        UUID actorId = UUID.randomUUID();
        WorkflowAdvancedEvent event = new WorkflowAdvancedEvent(
            this, UUID.randomUUID(), "start", "task-1", "next", null, actorId
        );

        workflowAuditListener.onWorkflowAdvanced(event);

        ArgumentCaptor<UUID> actorCaptor = ArgumentCaptor.forClass(UUID.class);
        verify(auditService).log(actorCaptor.capture(), any(), any(), any(), any());
        assertEquals(actorId, actorCaptor.getValue());
    }

    @Test
    void onWorkflowAdvanced_withNullComment_logsEmptyString() {
        UUID instanceId = UUID.randomUUID();

        WorkflowAdvancedEvent event = new WorkflowAdvancedEvent(
            this, instanceId, "start", "task-1", "next", null
        );

        workflowAuditListener.onWorkflowAdvanced(event);

        ArgumentCaptor<Map<String, Object>> metadataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(auditService).log(any(), any(), any(), any(), metadataCaptor.capture());

        Map<String, Object> metadata = metadataCaptor.getValue();
        assertEquals("", metadata.get("comment"));
    }

    @Test
    void onWorkflowAdvanced_capturesAllEventData() {
        UUID instanceId = UUID.randomUUID();
        String fromNodeId = "approval-node";
        String toNodeId = "decision-node";
        String action = "reject";
        String comment = "Need more information";

        WorkflowAdvancedEvent event = new WorkflowAdvancedEvent(
            this, instanceId, fromNodeId, toNodeId, action, comment
        );

        workflowAuditListener.onWorkflowAdvanced(event);

        ArgumentCaptor<Map<String, Object>> metadataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(auditService).log(any(), any(), any(), any(), metadataCaptor.capture());

        Map<String, Object> metadata = metadataCaptor.getValue();
        assertEquals(4, metadata.size());
        assertTrue(metadata.containsKey("fromNode"));
        assertTrue(metadata.containsKey("toNode"));
        assertTrue(metadata.containsKey("action"));
        assertTrue(metadata.containsKey("comment"));
    }
}
