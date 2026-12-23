package com.ibpa.workflow.dto;

import java.time.Instant;
import java.util.UUID;

public record WorkflowInstanceDto(
        UUID id,
        UUID definitionId,
        String status,
        String currentNodeId,
        Instant startedAt,
        Instant completedAt,
        Instant failedAt,
        String errorMessage
) {}
