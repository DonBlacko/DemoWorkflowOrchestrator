package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.application.DraftStep;

public record DraftStepResponse(DraftResponse draft, StepResponse step) {

    static DraftStepResponse from(DraftStep opened) {
        return new DraftStepResponse(DraftResponse.from(opened.draft()), StepResponse.from(opened));
    }
}
