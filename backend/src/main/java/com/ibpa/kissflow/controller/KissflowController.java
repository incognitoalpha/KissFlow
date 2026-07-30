package com.ibpa.kissflow.controller;

import com.ibpa.kissflow.service.KissflowExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/kissflow")
@RequiredArgsConstructor
public class KissflowController {

    private final KissflowExportService exportService;

    @PostMapping("/export/{workflowId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<Map<String, String>> exportWorkflow(@PathVariable UUID workflowId) {
        try {
            exportService.exportWorkflow(workflowId);
            return ResponseEntity.ok(Map.of("message", "Workflow exported to Kissflow successfully"));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Failed to export workflow: " + e.getMessage()));
        }
    }
}
