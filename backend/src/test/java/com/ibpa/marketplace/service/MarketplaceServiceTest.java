package com.ibpa.marketplace.service;

import com.ibpa.marketplace.entity.WorkflowTemplate;
import com.ibpa.marketplace.repository.WorkflowTemplateRepository;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.service.WorkflowEngineService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarketplaceServiceTest {

    @Mock
    private WorkflowTemplateRepository templateRepo;

    @Mock
    private WorkflowEngineService workflowService;

    @InjectMocks
    private MarketplaceService marketplaceService;

    @Test
    void listPublicTemplates_returnsAllPublicTemplates() {
        WorkflowTemplate template1 = new WorkflowTemplate();
        template1.setId(UUID.randomUUID());
        template1.setName("Template 1");
        template1.setIsPublic(true);
        template1.setCloneCount(10);

        WorkflowTemplate template2 = new WorkflowTemplate();
        template2.setId(UUID.randomUUID());
        template2.setName("Template 2");
        template2.setIsPublic(true);
        template2.setCloneCount(5);

        when(templateRepo.findByIsPublicTrueOrderByCloneCountDesc())
                .thenReturn(List.of(template1, template2));

        List<WorkflowTemplate> result = marketplaceService.listPublicTemplates();

        assertEquals(2, result.size());
        assertEquals("Template 1", result.get(0).getName());
        assertEquals(10, result.get(0).getCloneCount());
        verify(templateRepo).findByIsPublicTrueOrderByCloneCountDesc();
    }

    @Test
    void listByCategory_returnsFilteredTemplates() {
        String category = "HR";

        WorkflowTemplate template = new WorkflowTemplate();
        template.setId(UUID.randomUUID());
        template.setName("HR Template");
        template.setCategory(category);
        template.setIsPublic(true);

        when(templateRepo.findByCategoryAndIsPublicTrueOrderByCloneCountDesc(category))
                .thenReturn(List.of(template));

        List<WorkflowTemplate> result = marketplaceService.listByCategory(category);

        assertEquals(1, result.size());
        assertEquals("HR Template", result.get(0).getName());
        assertEquals(category, result.get(0).getCategory());
        verify(templateRepo).findByCategoryAndIsPublicTrueOrderByCloneCountDesc(category);
    }

    @Test
    void cloneTemplate_withValidTemplate_clonesSuccessfully() {
        UUID templateId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        WorkflowTemplate template = new WorkflowTemplate();
        template.setId(templateId);
        template.setName("Original Template");
        template.setDescription("Original Description");
        template.setGraphJson("{\"nodes\":[],\"edges\":[]}");
        template.setCloneCount(5);

        WorkflowDefinition clonedWorkflow = new WorkflowDefinition();
        clonedWorkflow.setId(UUID.randomUUID());
        clonedWorkflow.setName("Original Template (Copy)");

        when(templateRepo.findById(templateId)).thenReturn(Optional.of(template));
        when(templateRepo.save(any(WorkflowTemplate.class))).thenReturn(template);
        when(workflowService.createDefinition(
                eq("Original Template (Copy)"),
                eq("Original Description"),
                eq("{\"nodes\":[],\"edges\":[]}"),
                eq(userId)
        )).thenReturn(clonedWorkflow);

        WorkflowDefinition result = marketplaceService.cloneTemplate(templateId, userId);

        assertNotNull(result);
        assertEquals("Original Template (Copy)", result.getName());
        assertEquals(6, template.getCloneCount()); // Incremented from 5 to 6
        verify(templateRepo).save(template);
        verify(workflowService).createDefinition(
                "Original Template (Copy)",
                "Original Description",
                "{\"nodes\":[],\"edges\":[]}",
                userId
        );
    }

    @Test
    void cloneTemplate_withNonExistentTemplate_throwsException() {
        UUID templateId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(templateRepo.findById(templateId)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> marketplaceService.cloneTemplate(templateId, userId));

        verify(templateRepo, never()).save(any());
        verify(workflowService, never()).createDefinition(any(), any(), any(), any());
    }

    @Test
    void cloneTemplate_incrementsCloneCountFromZero() {
        UUID templateId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        WorkflowTemplate template = new WorkflowTemplate();
        template.setId(templateId);
        template.setName("New Template");
        template.setDescription("Description");
        template.setGraphJson("{}");
        template.setCloneCount(0);

        when(templateRepo.findById(templateId)).thenReturn(Optional.of(template));
        when(templateRepo.save(any(WorkflowTemplate.class))).thenReturn(template);
        when(workflowService.createDefinition(any(), any(), any(), any()))
                .thenReturn(new WorkflowDefinition());

        marketplaceService.cloneTemplate(templateId, userId);

        assertEquals(1, template.getCloneCount());
        verify(templateRepo).save(template);
    }
}
