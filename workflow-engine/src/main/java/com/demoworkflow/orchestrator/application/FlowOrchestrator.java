package com.demoworkflow.orchestrator.application;

import com.demoworkflow.orchestrator.domain.Draft;
import com.demoworkflow.orchestrator.domain.DraftStatus;
import com.demoworkflow.orchestrator.domain.FlowDefinition;
import com.demoworkflow.orchestrator.domain.Identity;
import com.demoworkflow.orchestrator.domain.RequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Orchestrator use cases. It does not know about HTTP, MongoDB, or Redis:
 * configuration comes in through {@link FlowCatalog} and the draft through {@link DraftStore}.
 */
public final class FlowOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(FlowOrchestrator.class);

    private final FlowCatalog flows;
    private final DraftStore drafts;
    private final Clock clock;
    private final Duration draftTtl;

    public FlowOrchestrator(FlowCatalog flows, DraftStore drafts, Clock clock, Duration draftTtl) {
        this.flows = flows;
        this.drafts = drafts;
        this.clock = clock;
        this.draftTtl = draftTtl;
    }

    public List<FlowDefinition> products() {
        return flows.findAll();
    }

    public FlowDefinition product(String productId) {
        return requireFlow(Identity.require(productId, "productId"));
    }

    public Draft draft(String productId, String customerId) {
        var flow = requireFlow(Identity.require(productId, "productId"));
        return requireDraft(flow.productId(), Identity.require(customerId, "customerId"));
    }

    public DraftStep open(String productId, String customerId, boolean startFresh) {
        var flow = requireFlow(Identity.require(productId, "productId"));
        var customer = Identity.require(customerId, "customerId");
        if (startFresh) {
            drafts.delete(flow.productId(), customer);
            return openNew(flow, customer);
        }
        return drafts.find(flow.productId(), customer)
                .map(existing -> view(flow, existing, existing.currentStepKey()))
                .orElseGet(() -> openNew(flow, customer));
    }

    public DraftStep step(String productId, String customerId, String stepKey) {
        var flow = requireFlow(Identity.require(productId, "productId"));
        var customer = Identity.require(customerId, "customerId");
        var step = Identity.require(stepKey, "stepKey");
        var draft = requireDraft(flow.productId(), customer);
        ensureReached(flow, draft, step);
        return view(flow, draft, step);
    }

    public DraftStep save(String productId, String customerId, String stepKey, Map<String, Object> answers) {
        var flow = requireFlow(Identity.require(productId, "productId"));
        var customer = Identity.require(customerId, "customerId");
        var step = Identity.require(stepKey, "stepKey");
        var draft = requireMutable(flow.productId(), customer);
        ensureReached(flow, draft, step);
        var now = clock.instant();
        var updated = draft.withAnswer(step, copy(answers), now, now.plus(draftTtl));
        drafts.save(updated, draftTtl);
        return view(flow, updated, step);
    }

    public Confirmation confirm(String productId, String customerId, String stepKey, Map<String, Object> answers) {
        var flow = requireFlow(Identity.require(productId, "productId"));
        var customer = Identity.require(customerId, "customerId");
        var step = Identity.require(stepKey, "stepKey");
        var draft = requireMutable(flow.productId(), customer);
        if (!draft.currentStepKey().equals(step)) {
            throw new RequestException(
                    RequestException.Kind.STEP_NOT_CURRENT,
                    "Only the current step can be confirmed (" + draft.currentStepKey() + ")."
            );
        }
        flow.requireStep(step);
        var now = clock.instant();
        var expiresAt = now.plus(draftTtl);
        var saved = draft.withAnswer(step, copy(answers), now, expiresAt);
        var next = flow.next(step);
        if (next.isEmpty()) {
            var pending = saved.pending(expiresAt);
            drafts.save(pending, draftTtl);
            log.info("Draft pending close. productId={} customerId={} flowId={}",
                    flow.productId(), customer, pending.flowId());
            return new Confirmation(pending, null);
        }
        var advanced = saved.advanceTo(next.get().stepKey(), expiresAt);
        drafts.save(advanced, draftTtl);
        return new Confirmation(advanced, view(flow, advanced, advanced.currentStepKey()));
    }

    public void acknowledge(String productId, String customerId) {
        var flow = requireFlow(Identity.require(productId, "productId"));
        var customer = Identity.require(customerId, "customerId");
        var draft = requireDraft(flow.productId(), customer);
        if (draft.status() != DraftStatus.PENDING_CONFIRMATION) {
            throw new RequestException(
                    RequestException.Kind.DRAFT_NOT_PENDING,
                    "The draft is not pending close yet."
            );
        }
        drafts.delete(flow.productId(), customer);
        log.info("Draft closed. productId={} customerId={} flowId={}",
                flow.productId(), customer, draft.flowId());
    }

    private DraftStep openNew(FlowDefinition flow, String customerId) {
        var first = flow.first();
        var now = clock.instant();
        var draft = new Draft(
                UUID.randomUUID().toString(),
                flow.productId(),
                customerId,
                first.stepKey(),
                first.stepKey(),
                DraftStatus.IN_PROGRESS,
                Map.of(),
                now.plus(draftTtl)
        );
        drafts.save(draft, draftTtl);
        return view(flow, draft, first.stepKey());
    }

    private DraftStep view(FlowDefinition flow, Draft draft, String stepKey) {
        var step = flow.requireStep(stepKey);
        return new DraftStep(draft, step, draft.payload(stepKey));
    }

    private void ensureReached(FlowDefinition flow, Draft draft, String stepKey) {
        flow.requireStep(stepKey);
        if (!flow.reached(draft.furthestStepKey(), stepKey)) {
            throw new RequestException(
                    RequestException.Kind.STEP_NOT_REACHED,
                    "Step " + stepKey + " is not available yet."
            );
        }
    }

    private Draft requireMutable(String productId, String customerId) {
        var draft = requireDraft(productId, customerId);
        if (draft.status() == DraftStatus.PENDING_CONFIRMATION) {
            throw new RequestException(
                    RequestException.Kind.DRAFT_CLOSED,
                    "The draft is pending close. Confirm the close or start over."
            );
        }
        return draft;
    }

    private FlowDefinition requireFlow(String productId) {
        return flows.find(productId).orElseThrow(() -> new RequestException(
                RequestException.Kind.UNKNOWN_FLOW,
                "There is no flow for product " + productId + "."
        ));
    }

    private Draft requireDraft(String productId, String customerId) {
        return drafts.find(productId, customerId).orElseThrow(() -> new RequestException(
                RequestException.Kind.DRAFT_NOT_FOUND,
                "There is no draft for this customer and product."
        ));
    }

    private static Map<String, Object> copy(Map<String, Object> answers) {
        if (answers == null) {
            return Map.of();
        }
        return new LinkedHashMap<>(answers);
    }
}
