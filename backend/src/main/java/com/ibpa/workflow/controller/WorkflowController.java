package com.ibpa.workflow.controller;

import com.ibpa.workflow.dto.CreateWorkflowRequest;
import com.ibpa.workflow.dto.TaskActionRequest;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.service.WorkflowEngineService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/workflows")
@RequiredArgsConstructor
public class WorkflowController {

    private final WorkflowEngineService workflowService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<WorkflowDefinition> createWorkflow(
            @Valid @RequestBody CreateWorkflowRequest request,
            Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        WorkflowDefinition definition = workflowService.createDefinition(
                request.name(),
                request.description(),
                request.graphJson(),
                userId
        );
        return ResponseEntity.ok(definition);
    }

    @PutMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<WorkflowDefinition> publishWorkflow(@PathVariable UUID id) {
        return ResponseEntity.ok(workflowService.publishDefinition(id));
    }

    @PostMapping("/{id}/instances")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")
    public ResponseEntity<WorkflowInstance> startInstance(@PathVariable UUID id, Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(workflowService.startInstance(id, userId));
    }

    @PostMapping("/instances/{instanceId}/advance")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<WorkflowInstance> advanceInstance(
            @PathVariable UUID instanceId,
            @Valid @RequestBody TaskActionRequest request) {
        return ResponseEntity.ok(workflowService.advance(instanceId, request.action(), request.comment()));
    }

    @GetMapping("/instances/{instanceId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")
    public ResponseEntity<WorkflowInstance> getInstance(@PathVariable UUID instanceId) {
        return ResponseEntity.ok(workflowService.getInstance(instanceId));
    }
}
