package com.demoworkflow.orchestrator.application;

import com.demoworkflow.orchestrator.domain.Draft;
import com.demoworkflow.orchestrator.domain.DraftStatus;
import com.demoworkflow.orchestrator.domain.FlowDefinition;
import com.demoworkflow.orchestrator.domain.FlowStep;
import com.demoworkflow.orchestrator.domain.RequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlowOrchestratorTest {

    private static final Instant START = Instant.parse("2026-11-26T13:00:00Z");
    private static final Duration TTL = Duration.ofHours(12);

    private MutableClock clock;
    private InMemoryFlowCatalog flows;
    private InMemoryDraftStore drafts;
    private FlowOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(START);
        flows = new InMemoryFlowCatalog();
        drafts = new InMemoryDraftStore();
        flows.save(sale());
        orchestrator = new FlowOrchestrator(flows, drafts, clock, TTL);
    }

    @Test
    void abandonedCartCanBeResumedEditedAndClosedAfterAck() {
        var opened = orchestrator.open("sale", "customer-1", false);
        assertEquals("customer", opened.draft().currentStepKey());
        assertEquals(START.plus(TTL), opened.draft().expiresAt());
        assertEquals(TTL, drafts.lastTtl);

        confirm("customer", Map.of("fullName", "Ada", "email", "ada@example.com"));
        confirm("product", Map.of("sku", "A1", "quantity", 2));
        confirm("terms", Map.of("term", "30 days"));

        var saved = orchestrator.save("sale", "customer-1", "payment", Map.of("paymentMethod", "card"));
        assertEquals("payment", saved.draft().currentStepKey());
        assertEquals("card", saved.answers().get("paymentMethod"));
        assertEquals(DraftStatus.IN_PROGRESS, saved.draft().status());

        var customer = orchestrator.step("sale", "customer-1", "customer");
        assertEquals("Ada", customer.answers().get("fullName"));
        assertEquals("payment", customer.draft().currentStepKey());

        var edited = orchestrator.save("sale", "customer-1", "customer", Map.of("fullName", "Ada Lovelace", "email", "ada@example.com"));
        assertEquals("Ada Lovelace", edited.answers().get("fullName"));
        assertEquals("payment", edited.draft().currentStepKey());
        assertEquals("card", edited.draft().payload("payment").get("paymentMethod"));
        assertEquals("30 days", edited.draft().payload("terms").get("term"));

        confirm("payment", Map.of("paymentMethod", "card"));
        var pending = orchestrator.confirm("sale", "customer-1", "confirmation", Map.of("accepted", true));
        assertTrue(pending.pendingConfirmation());
        assertEquals(DraftStatus.PENDING_CONFIRMATION, pending.draft().status());
        assertEquals("Ada Lovelace", pending.draft().payload("customer").get("fullName"));
        assertEquals(true, pending.draft().payload("confirmation").get("accepted"));
        assertTrue(drafts.find("sale", "customer-1").isPresent());

        assertThrows(RequestException.class, () ->
                orchestrator.save("sale", "customer-1", "payment", Map.of("paymentMethod", "cash")));

        orchestrator.acknowledge("sale", "customer-1");
        assertTrue(drafts.find("sale", "customer-1").isEmpty());
        assertEquals("sale", flows.find("sale").orElseThrow().productId());
    }

    @Test
    void resumeDoesNotExtendTheWindowUntilTheCustomerWrites() {
        orchestrator.open("sale", "customer-1", false);
        clock.advance(Duration.ofHours(2));
        var resumed = orchestrator.open("sale", "customer-1", false);
        assertEquals(START.plus(TTL), resumed.draft().expiresAt());

        var saved = orchestrator.save("sale", "customer-1", "customer", Map.of("fullName", "Ada"));
        assertEquals(START.plus(Duration.ofHours(2)).plus(TTL), saved.draft().expiresAt());
        assertEquals(TTL, drafts.lastTtl);
    }

    @Test
    void freshStartReplacesTheDraft() {
        var first = orchestrator.open("sale", "customer-1", false);
        orchestrator.save("sale", "customer-1", "customer", Map.of("fullName", "Ada"));

        var fresh = orchestrator.open("sale", "customer-1", true);
        assertNotEquals(first.draft().flowId(), fresh.draft().flowId());
        assertEquals("customer", fresh.draft().currentStepKey());
        assertTrue(fresh.answers().isEmpty());
        assertTrue(fresh.draft().answers().isEmpty());
    }

    @Test
    void cannotOpenOrConfirmAStepThatIsNotReached() {
        orchestrator.open("sale", "customer-1", false);
        var notReached = assertThrows(RequestException.class, () ->
                orchestrator.step("sale", "customer-1", "payment"));
        assertEquals(RequestException.Kind.STEP_NOT_REACHED, notReached.kind());

        var notCurrent = assertThrows(RequestException.class, () ->
                orchestrator.confirm("sale", "customer-1", "payment", Map.of("paymentMethod", "card")));
        assertEquals(RequestException.Kind.STEP_NOT_CURRENT, notCurrent.kind());
        assertEquals("customer", drafts.find("sale", "customer-1").orElseThrow().currentStepKey());
    }

    @Test
    void ackBeforeTheLastStepIsRejectedAndTheDraftStays() {
        orchestrator.open("sale", "customer-1", false);
        var error = assertThrows(RequestException.class, () -> orchestrator.acknowledge("sale", "customer-1"));
        assertEquals(RequestException.Kind.DRAFT_NOT_PENDING, error.kind());
        assertTrue(drafts.find("sale", "customer-1").isPresent());
    }

    @Test
    void unknownProductAndMissingDraft() {
        var unknown = assertThrows(RequestException.class, () -> orchestrator.product("other"));
        assertEquals(RequestException.Kind.UNKNOWN_FLOW, unknown.kind());

        var missing = assertThrows(RequestException.class, () -> orchestrator.draft("sale", "customer-1"));
        assertEquals(RequestException.Kind.DRAFT_NOT_FOUND, missing.kind());
    }

    @Test
    void eachCustomerHasASeparateDraft() {
        orchestrator.open("sale", "customer-1", false);
        orchestrator.save("sale", "customer-1", "customer", Map.of("fullName", "Ada"));
        var other = orchestrator.open("sale", "customer-2", false);
        assertTrue(other.answers().isEmpty());
        assertEquals("Ada", orchestrator.draft("sale", "customer-1").payload("customer").get("fullName"));
    }

    @Test
    void pendingDraftStaysReadableForABusinessRetry() {
        confirm("customer", Map.of("fullName", "Ada"));
        confirm("product", Map.of("sku", "A1"));
        confirm("terms", Map.of("term", "30 days"));
        confirm("payment", Map.of("paymentMethod", "card"));
        orchestrator.confirm("sale", "customer-1", "confirmation", Map.of("accepted", true));

        var draft = orchestrator.draft("sale", "customer-1");
        assertEquals(DraftStatus.PENDING_CONFIRMATION, draft.status());
        assertEquals("card", draft.payload("payment").get("paymentMethod"));
        var step = orchestrator.step("sale", "customer-1", "payment");
        assertEquals("card", step.answers().get("paymentMethod"));
    }

    private void confirm(String stepKey, Map<String, Object> answers) {
        if (drafts.find("sale", "customer-1").isEmpty()) {
            orchestrator.open("sale", "customer-1", false);
        }
        orchestrator.confirm("sale", "customer-1", stepKey, answers);
    }

    private static FlowDefinition sale() {
        return new FlowDefinition(
                "sale",
                "Sale",
                Map.of("flowType", "sale"),
                List.of(
                        step("customer", 1),
                        step("product", 2),
                        step("terms", 3),
                        step("payment", 4),
                        step("confirmation", 5)
                )
        );
    }

    private static FlowStep step(String key, int order) {
        return new FlowStep(key, order, Map.of(
                "type", "default",
                "components", List.of(Map.of("key", key, "label", key, "type", "textfield"))
        ));
    }

    private static final class MutableClock extends Clock {
        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }
    }

    private static final class InMemoryFlowCatalog implements FlowCatalog {
        private final Map<String, FlowDefinition> data = new HashMap<>();

        @Override
        public Optional<FlowDefinition> find(String productId) {
            return Optional.ofNullable(data.get(productId));
        }

        @Override
        public java.util.List<FlowDefinition> findAll() {
            return java.util.List.copyOf(data.values());
        }

        @Override
        public void save(FlowDefinition flow) {
            data.put(flow.productId(), flow);
        }
    }

    private static final class InMemoryDraftStore implements DraftStore {
        private final Map<String, Draft> data = new HashMap<>();
        private Duration lastTtl;

        @Override
        public Optional<Draft> find(String productId, String customerId) {
            return Optional.ofNullable(data.get(productId + ":" + customerId));
        }

        @Override
        public void save(Draft draft, Duration ttl) {
            lastTtl = ttl;
            data.put(draft.productId() + ":" + draft.customerId(), draft);
        }

        @Override
        public void delete(String productId, String customerId) {
            data.remove(productId + ":" + customerId);
        }
    }
}
