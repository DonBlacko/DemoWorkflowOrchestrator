package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.domain.Draft;
import com.demoworkflow.orchestrator.domain.DraftStatus;

import java.time.Instant;
import java.util.Map;

public record DraftResponse(
        String flowId,
        String productId,
        String customerId,
        String currentStepKey,
        String furthestStepKey,
        DraftStatus status,
        Instant expiresAt,
        boolean resumable,
        Map<String, Map<String, Object>> answers
) {

    static DraftResponse from(Draft draft) {
        return new DraftResponse(
                draft.flowId(),
                draft.productId(),
                draft.customerId(),
                draft.currentStepKey(),
                draft.furthestStepKey(),
                draft.status(),
                draft.expiresAt(),
                true,
                draft.payloads()
        );
    }
}
