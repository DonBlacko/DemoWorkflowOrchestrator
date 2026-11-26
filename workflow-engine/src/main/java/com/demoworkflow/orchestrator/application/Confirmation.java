package com.demoworkflow.orchestrator.application;

import com.demoworkflow.orchestrator.domain.Draft;

public record Confirmation(Draft draft, DraftStep nextStep) {

    public boolean pendingConfirmation() {
        return nextStep == null;
    }
}
