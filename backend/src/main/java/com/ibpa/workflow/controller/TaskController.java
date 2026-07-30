package com.ibpa.workflow.controller;

import com.ibpa.workflow.dto.TaskDto;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final WorkflowTaskRepository taskRepository;

    @GetMapping("/my-tasks")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")
    public ResponseEntity<List<TaskDto>> getMyTasks(Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        List<WorkflowTask> tasks = taskRepository.findByAssignedToId(userId);

        List<TaskDto> dtos = tasks.stream()
                .map(t -> new TaskDto(
                        t.getId(),
                        t.getNodeLabel(),
                        t.getNodeType(),
                        t.getStatus().name(),
                        t.getInstance().getId(),
                        t.getSlaDeadline(),
                        t.getSlaBreached(),
                        t.getCreatedAt()
                ))
                .toList();

        return ResponseEntity.ok(dtos);
    }
}
