package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.application.Confirmation;

public record ConfirmationResponse(DraftResponse draft, boolean pendingConfirmation, StepResponse step) {

    static ConfirmationResponse from(Confirmation confirmation) {
        var next = confirmation.nextStep() == null ? null : StepResponse.from(confirmation.nextStep());
        return new ConfirmationResponse(
                DraftResponse.from(confirmation.draft()),
                confirmation.pendingConfirmation(),
                next
        );
    }
}
