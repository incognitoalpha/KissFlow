package com.ibpa.marketplace.service;

import com.ibpa.common.exception.NotFoundException;
import com.ibpa.marketplace.entity.WorkflowTemplate;
import com.ibpa.marketplace.repository.WorkflowTemplateRepository;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.service.WorkflowEngineService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MarketplaceService {

    private final WorkflowTemplateRepository templateRepo;
    private final WorkflowEngineService workflowService;

    public List<WorkflowTemplate> listPublicTemplates() {
        return templateRepo.findByIsPublicTrueOrderByCloneCountDesc();
    }

    public List<WorkflowTemplate> listByCategory(String category) {
        return templateRepo.findByCategoryAndIsPublicTrueOrderByCloneCountDesc(category);
    }

    @Transactional
    public WorkflowDefinition cloneTemplate(UUID templateId, UUID userId) {
        WorkflowTemplate template = templateRepo.findById(templateId)
                .orElseThrow(() -> new NotFoundException("Template not found"));

        if (!Boolean.TRUE.equals(template.getIsPublic())) {
            throw new NotFoundException("Template not found");
        }

        template.setCloneCount(template.getCloneCount() + 1);
        templateRepo.save(template);

        return workflowService.createDefinition(
                template.getName() + " (Copy)",
                template.getDescription(),
                template.getGraphJson(),
                userId
        );
    }
}
