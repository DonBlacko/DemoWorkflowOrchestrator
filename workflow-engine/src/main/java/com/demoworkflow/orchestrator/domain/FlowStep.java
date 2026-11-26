package com.demoworkflow.orchestrator.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record FlowStep(String stepKey, int order, Map<String, Object> formSchema) {

    public FlowStep {
        if (stepKey == null || stepKey.isBlank()) {
            throw new IllegalArgumentException("stepKey is empty");
        }
        if (order < 1) {
            throw new IllegalArgumentException("Step " + stepKey + " order must start at 1");
        }
        if (formSchema == null || !(formSchema.get("components") instanceof List<?> components) || components.isEmpty()) {
            throw new IllegalArgumentException("Step " + stepKey + " has no form-js components");
        }
        formSchema = Collections.unmodifiableMap(new LinkedHashMap<>(formSchema));
    }
}
