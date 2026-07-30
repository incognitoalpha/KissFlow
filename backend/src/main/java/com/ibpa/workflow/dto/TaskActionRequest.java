package com.ibpa.workflow.dto;

import jakarta.validation.constraints.NotBlank;

public record TaskActionRequest(
        @NotBlank String action,
        String comment
) {}
