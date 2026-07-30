package com.ibpa.workflow.dto;

import java.time.Instant;
import java.util.UUID;

public record TaskDto(
        UUID id,
        String label,
        String type,
        String status,
        UUID instanceId,
        Instant slaDeadline,
        Boolean slaBreached,
        Instant createdAt
) {}
