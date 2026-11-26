package com.demoworkflow.orchestrator.infra.redis;

import com.demoworkflow.orchestrator.domain.Draft;
import com.demoworkflow.orchestrator.domain.DraftStatus;
import com.demoworkflow.orchestrator.domain.StepAnswer;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

record StoredDraft(
        String flowId,
        String productId,
        String customerId,
        String currentStepKey,
        String furthestStepKey,
        DraftStatus status,
        Map<String, StoredAnswer> answers,
        Instant expiresAt
) {

    static StoredDraft from(Draft draft) {
        var answers = new LinkedHashMap<String, StoredAnswer>();
        draft.answers().forEach((stepKey, answer) ->
                answers.put(stepKey, new StoredAnswer(answer.payload(), answer.submittedAt())));
        return new StoredDraft(
                draft.flowId(),
                draft.productId(),
                draft.customerId(),
                draft.currentStepKey(),
                draft.furthestStepKey(),
                draft.status(),
                answers,
                draft.expiresAt()
        );
    }

    Draft toDraft(Instant ttlExpiry) {
        var restored = new LinkedHashMap<String, StepAnswer>();
        if (answers != null) {
            answers.forEach((stepKey, answer) ->
                    restored.put(stepKey, new StepAnswer(answer.payload(), answer.submittedAt())));
        }
        return new Draft(
                flowId,
                productId,
                customerId,
                currentStepKey,
                furthestStepKey,
                status,
                restored,
                ttlExpiry != null ? ttlExpiry : expiresAt
        );
    }

    record StoredAnswer(Map<String, Object> payload, Instant submittedAt) {
    }
}
