package com.ibpa.workflow.mapper;

import com.ibpa.workflow.dto.TaskDto;
import com.ibpa.workflow.dto.WorkflowDefinitionDto;
import com.ibpa.workflow.dto.WorkflowInstanceDto;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.entity.WorkflowTask;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class WorkflowMapper {

    public WorkflowDefinitionDto toDto(WorkflowDefinition definition) {
        return new WorkflowDefinitionDto(
                definition.getId(),
                definition.getName(),
                definition.getDescription(),
                definition.getVersion(),
                definition.getGraphJson(),
                definition.getIsPublished(),
                definition.getPublishedAt(),
                definition.getCreatedAt(),
                definition.getUpdatedAt()
        );
    }

    public List<WorkflowDefinitionDto> toDefinitionDtos(List<WorkflowDefinition> definitions) {
        return definitions.stream().map(this::toDto).toList();
    }

    public WorkflowInstanceDto toDto(WorkflowInstance instance) {
        UUID definitionId = instance.getDefinition() != null ? instance.getDefinition().getId() : null;
        return new WorkflowInstanceDto(
                instance.getId(),
                definitionId,
                instance.getStatus() != null ? instance.getStatus().name() : null,
                instance.getCurrentNodeId(),
                instance.getStartedAt(),
                instance.getCompletedAt(),
                instance.getFailedAt(),
                instance.getErrorMessage()
        );
    }

    public TaskDto toDto(WorkflowTask task) {
        UUID instanceId = task.getInstance() != null ? task.getInstance().getId() : null;
        return new TaskDto(
                task.getId(),
                task.getNodeLabel(),
                task.getNodeType(),
                task.getStatus() != null ? task.getStatus().name() : null,
                instanceId,
                task.getSlaDeadline(),
                task.getSlaBreached(),
                task.getCreatedAt()
        );
    }
}
