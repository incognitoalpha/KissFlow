package com.ibpa.analytics.service;

import com.ibpa.analytics.dto.WorkflowSummary;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.repository.WorkflowInstanceRepository;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final WorkflowInstanceRepository instanceRepository;
    private final WorkflowTaskRepository taskRepository;

    @Transactional(readOnly = true)
    public WorkflowSummary getWorkflowSummary(UUID definitionId) {
        List<WorkflowInstance> instances = instanceRepository.findByDefinitionId(definitionId);

        long total = instances.size();
        long completed = instances.stream()
                .filter(i -> i.getStatus() == WorkflowInstance.Status.COMPLETED)
                .count();
        long failed = instances.stream()
                .filter(i -> i.getStatus() == WorkflowInstance.Status.FAILED)
                .count();

        Long avgSeconds = instances.stream()
                .filter(i -> i.getStartedAt() != null && i.getCompletedAt() != null)
                .mapToLong(i -> Duration.between(i.getStartedAt(), i.getCompletedAt()).getSeconds())
                .average()
                .stream()
                .mapToObj(d -> (Long) (long) d)
                .findFirst()
                .orElse(0L);

        long slaBreaches = taskRepository.countByInstanceDefinitionIdAndSlaBreachedTrue(definitionId);

        return new WorkflowSummary(total, completed, failed, avgSeconds, slaBreaches);
    }
}
