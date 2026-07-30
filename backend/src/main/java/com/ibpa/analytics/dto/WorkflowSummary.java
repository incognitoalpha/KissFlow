package com.ibpa.analytics.dto;

public record WorkflowSummary(
        long totalInstances,
        long completedInstances,
        long failedInstances,
        Long avgCompletionTimeSeconds,
        long slaBreachCount
) {}
