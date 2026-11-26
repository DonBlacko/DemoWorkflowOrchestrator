package com.demoworkflow.orchestrator.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record SaveStepRequest(@NotBlank String customerId, @NotNull Map<String, Object> answers) {
}
