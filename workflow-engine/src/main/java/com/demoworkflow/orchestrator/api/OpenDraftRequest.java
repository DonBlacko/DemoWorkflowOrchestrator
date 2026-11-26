package com.demoworkflow.orchestrator.api;

import jakarta.validation.constraints.NotBlank;

public record OpenDraftRequest(@NotBlank String customerId, Boolean startFresh) {

    public boolean fresh() {
        return Boolean.TRUE.equals(startFresh);
    }
}
