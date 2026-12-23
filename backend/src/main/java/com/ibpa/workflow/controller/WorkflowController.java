package com.ibpa.workflow.controller;

import com.ibpa.workflow.dto.CreateWorkflowRequest;
import com.ibpa.workflow.dto.TaskActionRequest;
import com.ibpa.workflow.dto.WorkflowDefinitionDto;
import com.ibpa.workflow.dto.WorkflowInstanceDto;
import com.ibpa.workflow.mapper.WorkflowMapper;
import com.ibpa.workflow.service.WorkflowEngineService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workflows")
@RequiredArgsConstructor
public class WorkflowController {

    private final WorkflowEngineService workflowService;
    private final WorkflowMapper workflowMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")
    public ResponseEntity<List<WorkflowDefinitionDto>> listWorkflows() {
        return ResponseEntity.ok(workflowMapper.toDefinitionDtos(workflowService.listDefinitions()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<WorkflowDefinitionDto> createWorkflow(
            @Valid @RequestBody CreateWorkflowRequest request,
            Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(workflowMapper.toDto(workflowService.createDefinition(
                request.name(),
                request.description(),
                request.graphJson(),
                userId
        )));
    }

    @PutMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<WorkflowDefinitionDto> publishWorkflow(@PathVariable UUID id) {
        return ResponseEntity.ok(workflowMapper.toDto(workflowService.publishDefinition(id)));
    }

    @PostMapping("/{id}/instances")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<WorkflowInstanceDto> startInstance(@PathVariable UUID id, Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(workflowMapper.toDto(workflowService.startInstance(id, userId)));
    }

    @PostMapping("/instances/{instanceId}/advance")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<WorkflowInstanceDto> advanceInstance(
            @PathVariable UUID instanceId,
            @Valid @RequestBody TaskActionRequest request,
            Authentication auth) {
        UUID actorId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(workflowMapper.toDto(
                workflowService.advance(instanceId, request.action(), request.comment(), actorId)));
    }

    @GetMapping("/instances/{instanceId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")
    public ResponseEntity<WorkflowInstanceDto> getInstance(@PathVariable UUID instanceId) {
        return ResponseEntity.ok(workflowMapper.toDto(workflowService.getInstance(instanceId)));
    }
}
