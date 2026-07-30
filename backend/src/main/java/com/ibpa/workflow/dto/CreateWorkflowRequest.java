package com.ibpa.workflow.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateWorkflowRequest(
        @NotBlank String name,
        String description,
        @NotBlank String graphJson
) {}
