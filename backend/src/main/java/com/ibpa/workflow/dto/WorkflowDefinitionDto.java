package com.ibpa.workflow.dto;

import java.time.Instant;
import java.util.UUID;

public record WorkflowDefinitionDto(
        UUID id,
        String name,
        String description,
        Integer version,
        String graphJson,
        Boolean isPublished,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt
) {}
