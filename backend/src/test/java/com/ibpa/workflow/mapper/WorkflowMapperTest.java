package com.ibpa.workflow.mapper;

import com.ibpa.workflow.dto.TaskDto;
import com.ibpa.workflow.dto.WorkflowDefinitionDto;
import com.ibpa.workflow.dto.WorkflowInstanceDto;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.entity.WorkflowTask;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorkflowMapperTest {

    private final WorkflowMapper mapper = new WorkflowMapper();

    @Test
    void toDto_mapsDefinitionFields() {
        UUID id = UUID.randomUUID();
        Instant created = Instant.parse("2026-01-01T00:00:00Z");
        Instant published = Instant.parse("2026-01-02T00:00:00Z");
        WorkflowDefinition definition = new WorkflowDefinition();
        definition.setId(id);
        definition.setName("Expense Approval");
        definition.setDescription("Two-step approval");
        definition.setVersion(2);
        definition.setGraphJson("{\"nodes\":[],\"edges\":[]}");
        definition.setIsPublished(true);
        definition.setPublishedAt(published);
        definition.setCreatedAt(created);
        definition.setUpdatedAt(created);

        WorkflowDefinitionDto dto = mapper.toDto(definition);

        assertEquals(id, dto.id());
        assertEquals("Expense Approval", dto.name());
        assertEquals("Two-step approval", dto.description());
        assertEquals(2, dto.version());
        assertEquals("{\"nodes\":[],\"edges\":[]}", dto.graphJson());
        assertEquals(true, dto.isPublished());
        assertEquals(published, dto.publishedAt());
        assertEquals(created, dto.createdAt());
    }

    @Test
    void toDto_mapsInstanceWithoutExposingRelations() {
        UUID instanceId = UUID.randomUUID();
        UUID definitionId = UUID.randomUUID();
        WorkflowDefinition definition = new WorkflowDefinition();
        definition.setId(definitionId);
        Instant started = Instant.parse("2026-01-03T00:00:00Z");
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);
        instance.setDefinition(definition);
        instance.setStatus(WorkflowInstance.Status.COMPLETED);
        instance.setCurrentNodeId("end-1");
        instance.setStartedAt(started);
        instance.setCompletedAt(started.plusSeconds(60));

        WorkflowInstanceDto dto = mapper.toDto(instance);

        assertEquals(instanceId, dto.id());
        assertEquals(definitionId, dto.definitionId());
        assertEquals("COMPLETED", dto.status());
        assertEquals("end-1", dto.currentNodeId());
        assertEquals(started, dto.startedAt());
        assertEquals(started.plusSeconds(60), dto.completedAt());
        assertNull(dto.errorMessage());
    }

    @Test
    void toDto_mapsTaskFieldsAndInstanceId() {
        UUID taskId = UUID.randomUUID();
        UUID instanceId = UUID.randomUUID();
        Instant deadline = Instant.parse("2026-01-04T00:00:00Z");
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);
        WorkflowTask task = new WorkflowTask();
        task.setId(taskId);
        task.setInstance(instance);
        task.setNodeLabel("Manager Approval");
        task.setNodeType("approval");
        task.setStatus(WorkflowTask.Status.PENDING);
        task.setSlaDeadline(deadline);
        task.setSlaBreached(false);

        TaskDto dto = mapper.toDto(task);

        assertEquals(taskId, dto.id());
        assertEquals("Manager Approval", dto.label());
        assertEquals("approval", dto.type());
        assertEquals("PENDING", dto.status());
        assertEquals(instanceId, dto.instanceId());
        assertEquals(deadline, dto.slaDeadline());
        assertEquals(false, dto.slaBreached());
    }
}
