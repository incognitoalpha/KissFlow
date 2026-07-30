package com.ibpa.audit.controller;

import com.ibpa.audit.entity.AuditLog;
import com.ibpa.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/{entityType}/{entityId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")
    public List<AuditLog> getAuditTrail(
            @PathVariable String entityType,
            @PathVariable UUID entityId) {
        return auditService.getEntityAuditTrail(entityType, entityId);
    }
}
