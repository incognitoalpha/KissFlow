package com.ibpa.analytics.service;

import com.ibpa.analytics.dto.WorkflowSummary;
import com.ibpa.workflow.repository.WorkflowInstanceRepository;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final WorkflowInstanceRepository instanceRepository;
    private final WorkflowTaskRepository taskRepository;

    public WorkflowSummary getWorkflowSummary(UUID definitionId) {
        var instances = instanceRepository.findAll().stream()
                .filter(i -> i.getDefinition().getId().equals(definitionId))
                .toList();

        long total = instances.size();
        long completed = instances.stream()
                .filter(i -> "COMPLETED".equals(i.getStatus().name()))
                .count();
        long failed = instances.stream()
                .filter(i -> "FAILED".equals(i.getStatus().name()))
                .count();

        Long avgSeconds = instances.stream()
                .filter(i -> i.getCompletedAt() != null)
                .mapToLong(i -> Duration.between(i.getStartedAt(), i.getCompletedAt()).getSeconds())
                .average()
                .stream()
                .mapToLong(d -> (long) d)
                .findFirst()
                .orElse(0L);

        long slaBreaches = taskRepository.findAll().stream()
                .filter(t -> instances.stream().anyMatch(i -> i.getId().equals(t.getInstance().getId())))
                .filter(t -> Boolean.TRUE.equals(t.getSlaBreached()))
                .count();

        return new WorkflowSummary(total, completed, failed, avgSeconds, slaBreaches);
    }
}
