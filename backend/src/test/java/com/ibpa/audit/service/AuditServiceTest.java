package com.ibpa.audit.service;

import com.ibpa.audit.entity.AuditLog;
import com.ibpa.audit.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditService auditService;

    @Test
    void log_withAllFields_createsAuditLog() {
        UUID actorId = UUID.randomUUID();
        UUID entityId = UUID.randomUUID();
        Map<String, Object> metadata = Map.of("key", "value", "count", 42);

        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        auditService.log(actorId, "WORKFLOW_CREATED", "WorkflowDefinition", entityId, metadata);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertEquals(actorId, saved.getActorId());
        assertEquals("WORKFLOW_CREATED", saved.getAction());
        assertEquals("WorkflowDefinition", saved.getEntityType());
        assertEquals(entityId, saved.getEntityId());
        assertEquals(metadata, saved.getMetadata());
    }

    @Test
    void log_withNullActor_stillCreatesLog() {
        UUID entityId = UUID.randomUUID();

        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        auditService.log(null, "SYSTEM_ACTION", "WorkflowInstance", entityId, Map.of());

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertNull(saved.getActorId());
        assertEquals("SYSTEM_ACTION", saved.getAction());
    }

    @Test
    void log_withNullMetadata_createsLogWithoutMetadata() {
        UUID entityId = UUID.randomUUID();

        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        auditService.log(UUID.randomUUID(), "ACTION", "Entity", entityId, null);

        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void getEntityAuditTrail_returnsLogsInOrder() {
        UUID entityId = UUID.randomUUID();
        AuditLog log1 = new AuditLog();
        log1.setAction("CREATED");
        AuditLog log2 = new AuditLog();
        log2.setAction("UPDATED");

        when(auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc("WorkflowDefinition", entityId))
                .thenReturn(List.of(log2, log1));

        List<AuditLog> result = auditService.getEntityAuditTrail("WorkflowDefinition", entityId);

        assertEquals(2, result.size());
        assertEquals("UPDATED", result.get(0).getAction());
        assertEquals("CREATED", result.get(1).getAction());
        verify(auditLogRepository).findByEntityTypeAndEntityIdOrderByCreatedAtDesc("WorkflowDefinition", entityId);
    }

    @Test
    void getEntityAuditTrail_withNoLogs_returnsEmptyList() {
        UUID entityId = UUID.randomUUID();

        when(auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(anyString(), any(UUID.class)))
                .thenReturn(List.of());

        List<AuditLog> result = auditService.getEntityAuditTrail("WorkflowDefinition", entityId);

        assertTrue(result.isEmpty());
    }
}
