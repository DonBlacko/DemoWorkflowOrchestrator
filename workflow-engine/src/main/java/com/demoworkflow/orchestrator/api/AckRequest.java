package com.demoworkflow.orchestrator.api;

import jakarta.validation.constraints.NotBlank;

public record AckRequest(@NotBlank String customerId) {
}
