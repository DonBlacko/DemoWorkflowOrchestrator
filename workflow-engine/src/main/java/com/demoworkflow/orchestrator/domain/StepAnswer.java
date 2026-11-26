package com.demoworkflow.orchestrator.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record StepAnswer(Map<String, Object> payload, Instant submittedAt) {

    public StepAnswer {
        var copy = new LinkedHashMap<String, Object>();
        if (payload != null) {
            copy.putAll(payload);
        }
        payload = Collections.unmodifiableMap(copy);
        if (submittedAt == null) {
            throw new IllegalArgumentException("submittedAt is empty");
        }
    }
}
