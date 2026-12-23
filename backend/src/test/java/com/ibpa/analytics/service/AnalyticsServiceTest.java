package com.ibpa.analytics.service;

import com.ibpa.analytics.dto.WorkflowSummary;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.repository.WorkflowInstanceRepository;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private WorkflowInstanceRepository instanceRepository;

    @Mock
    private WorkflowTaskRepository taskRepository;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    void getWorkflowSummary_computesCountsAverageAndBreaches() {
        UUID definitionId = UUID.randomUUID();

        WorkflowInstance completed = new WorkflowInstance();
        completed.setStatus(WorkflowInstance.Status.COMPLETED);
        completed.setStartedAt(Instant.now().minus(10, ChronoUnit.MINUTES));
        completed.setCompletedAt(Instant.now());

        WorkflowInstance failed = new WorkflowInstance();
        failed.setStatus(WorkflowInstance.Status.FAILED);

        WorkflowInstance running = new WorkflowInstance();
        running.setStatus(WorkflowInstance.Status.RUNNING);

        when(instanceRepository.findByDefinitionId(definitionId))
                .thenReturn(List.of(completed, failed, running));
        when(taskRepository.countByInstanceDefinitionIdAndSlaBreachedTrue(definitionId))
                .thenReturn(2L);

        WorkflowSummary summary = analyticsService.getWorkflowSummary(definitionId);

        assertEquals(3L, summary.totalInstances());
        assertEquals(1L, summary.completedInstances());
        assertEquals(1L, summary.failedInstances());
        assertEquals(2L, summary.slaBreachCount());
        assertEquals(600L, summary.avgCompletionTimeSeconds(), 2L);
        verify(instanceRepository).findByDefinitionId(definitionId);
        verify(taskRepository).countByInstanceDefinitionIdAndSlaBreachedTrue(definitionId);
    }

    @Test
    void getWorkflowSummary_withNoInstances_returnsZeroAverage() {
        UUID definitionId = UUID.randomUUID();
        when(instanceRepository.findByDefinitionId(definitionId)).thenReturn(List.of());
        when(taskRepository.countByInstanceDefinitionIdAndSlaBreachedTrue(definitionId)).thenReturn(0L);

        WorkflowSummary summary = analyticsService.getWorkflowSummary(definitionId);

        assertEquals(0L, summary.totalInstances());
        assertEquals(0L, summary.avgCompletionTimeSeconds());
        assertEquals(0L, summary.slaBreachCount());
    }
}
