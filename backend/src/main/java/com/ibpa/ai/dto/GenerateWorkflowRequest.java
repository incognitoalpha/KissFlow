package com.ibpa.ai.dto;

import jakarta.validation.constraints.NotBlank;

public record GenerateWorkflowRequest(@NotBlank String prompt) {}
