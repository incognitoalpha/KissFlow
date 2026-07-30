package com.ibpa.ai.controller;

import com.ibpa.ai.dto.GenerateWorkflowRequest;
import com.ibpa.ai.service.WorkflowGenerationService;
import com.ibpa.workflow.model.WorkflowGraph;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIController {

    private final WorkflowGenerationService workflowGenerationService;

    @PostMapping("/generate-workflow")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<WorkflowGraph> generateWorkflow(@Valid @RequestBody GenerateWorkflowRequest request) {
        return ResponseEntity.ok(workflowGenerationService.generate(request.prompt()));
    }
}
