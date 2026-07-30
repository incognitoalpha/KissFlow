package com.ibpa.marketplace.controller;

import com.ibpa.marketplace.entity.WorkflowTemplate;
import com.ibpa.marketplace.service.MarketplaceService;
import com.ibpa.workflow.entity.WorkflowDefinition;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/marketplace")
@RequiredArgsConstructor
public class MarketplaceController {

    private final MarketplaceService marketplaceService;

    @GetMapping("/templates")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")
    public List<WorkflowTemplate> listTemplates(@RequestParam(required = false) String category) {
        return category != null
                ? marketplaceService.listByCategory(category)
                : marketplaceService.listPublicTemplates();
    }

    @PostMapping("/templates/{templateId}/clone")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public WorkflowDefinition cloneTemplate(@PathVariable UUID templateId, Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        return marketplaceService.cloneTemplate(templateId, userId);
    }
}
