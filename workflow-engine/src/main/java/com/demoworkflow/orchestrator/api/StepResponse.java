package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.application.DraftStep;

import java.util.Map;

public record StepResponse(
        String stepKey,
        int order,
        Map<String, Object> formSchema,
        Map<String, Object> answers
) {

    static StepResponse from(DraftStep step) {
        return new StepResponse(step.step().stepKey(), step.step().order(), step.step().formSchema(), step.answers());
    }
}
