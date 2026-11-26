package com.demoworkflow.orchestrator.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record Draft(
        String flowId,
        String productId,
        String customerId,
        String currentStepKey,
        String furthestStepKey,
        DraftStatus status,
        Map<String, StepAnswer> answers,
        Instant expiresAt
) {

    public Draft {
        answers = answers == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(answers));
    }

    public Draft withAnswer(String stepKey, Map<String, Object> payload, Instant submittedAt, Instant expiresAt) {
        var updated = new LinkedHashMap<>(answers);
        updated.put(stepKey, new StepAnswer(payload, submittedAt));
        return new Draft(
                flowId,
                productId,
                customerId,
                currentStepKey,
                furthestStepKey,
                status,
                updated,
                expiresAt
        );
    }

    public Draft advanceTo(String nextStepKey, Instant expiresAt) {
        return new Draft(
                flowId,
                productId,
                customerId,
                nextStepKey,
                nextStepKey,
                DraftStatus.IN_PROGRESS,
                answers,
                expiresAt
        );
    }

    public Draft pending(Instant expiresAt) {
        return new Draft(
                flowId,
                productId,
                customerId,
                currentStepKey,
                furthestStepKey,
                DraftStatus.PENDING_CONFIRMATION,
                answers,
                expiresAt
        );
    }

    public Map<String, Object> payload(String stepKey) {
        var answer = answers.get(stepKey);
        return answer == null ? Map.of() : answer.payload();
    }

    public Map<String, Map<String, Object>> payloads() {
        var payloads = new LinkedHashMap<String, Map<String, Object>>();
        answers.forEach((stepKey, answer) -> payloads.put(stepKey, answer.payload()));
        return payloads;
    }
}
