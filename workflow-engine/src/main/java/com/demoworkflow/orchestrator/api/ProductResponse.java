package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.domain.FlowDefinition;
import com.demoworkflow.orchestrator.domain.FlowStep;

import java.util.List;
import java.util.Map;

public record ProductResponse(
        String productId,
        String name,
        Map<String, Object> attributes,
        List<StepConfigResponse> steps
) {

    public record StepConfigResponse(String stepKey, int order, Map<String, Object> formSchema) {

        static StepConfigResponse from(FlowStep step) {
            return new StepConfigResponse(step.stepKey(), step.order(), step.formSchema());
        }
    }

    static ProductResponse from(FlowDefinition flow) {
        return new ProductResponse(
                flow.productId(),
                flow.name(),
                flow.attributes(),
                flow.steps().stream().map(StepConfigResponse::from).toList()
        );
    }
}
