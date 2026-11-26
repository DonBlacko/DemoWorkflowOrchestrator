package com.demoworkflow.orchestrator.infra.redis;

import com.demoworkflow.orchestrator.domain.Draft;
import com.demoworkflow.orchestrator.domain.DraftStatus;
import com.demoworkflow.orchestrator.domain.StepAnswer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StoredDraftTest {

    @Test
    void jsonRoundTripKeepsAnswersAndTheRedisKey() throws Exception {
        var submittedAt = Instant.parse("2026-11-26T15:00:00Z");
        var expiresAt = submittedAt.plusSeconds(12 * 3600);
        var draft = new Draft(
                "flow-1",
                "sale",
                "customer-1",
                "payment",
                "payment",
                DraftStatus.IN_PROGRESS,
                Map.of("customer", new StepAnswer(Map.of("fullName", "Ada"), submittedAt)),
                expiresAt
        );
        var mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        var restored = mapper.readValue(mapper.writeValueAsString(StoredDraft.from(draft)), StoredDraft.class)
                .toDraft(expiresAt);

        assertEquals("sale:sale:customer-1", RedisDraftStore.key("sale", "customer-1"));
        assertEquals("Ada", restored.payload("customer").get("fullName"));
        assertEquals("payment", restored.currentStepKey());
        assertEquals(expiresAt, restored.expiresAt());
        assertEquals(submittedAt, restored.answers().get("customer").submittedAt());
    }
}
