package com.ibpa.workflow.controller;

import com.ibpa.workflow.dto.TaskDto;
import com.ibpa.workflow.mapper.WorkflowMapper;
import com.ibpa.workflow.service.WorkflowEngineService;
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

    private final WorkflowEngineService workflowService;
    private final WorkflowMapper workflowMapper;

    @GetMapping("/my-tasks")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")
    public ResponseEntity<List<TaskDto>> getMyTasks(Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        List<TaskDto> dtos = workflowService.getTasksForUser(userId).stream()
                .map(workflowMapper::toDto)
                .toList();
        return ResponseEntity.ok(dtos);
    }
}
