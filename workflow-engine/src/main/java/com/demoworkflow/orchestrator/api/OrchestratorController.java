package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.application.FlowOrchestrator;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products/{productId}")
public class OrchestratorController {

    private final FlowOrchestrator orchestrator;

    public OrchestratorController(FlowOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @GetMapping
    public ProductResponse product(@PathVariable String productId) {
        return ProductResponse.from(orchestrator.product(productId));
    }

    @GetMapping("/draft")
    public DraftResponse draft(@PathVariable String productId, @RequestParam String customerId) {
        return DraftResponse.from(orchestrator.draft(productId, customerId));
    }

    @PostMapping("/drafts")
    public DraftStepResponse open(@PathVariable String productId, @Valid @RequestBody OpenDraftRequest request) {
        return DraftStepResponse.from(orchestrator.open(productId, request.customerId(), request.fresh()));
    }

    @GetMapping("/draft/steps/{stepKey}")
    public DraftStepResponse step(
            @PathVariable String productId,
            @PathVariable String stepKey,
            @RequestParam String customerId
    ) {
        return DraftStepResponse.from(orchestrator.step(productId, customerId, stepKey));
    }

    @PutMapping("/draft/steps/{stepKey}")
    public DraftStepResponse save(
            @PathVariable String productId,
            @PathVariable String stepKey,
            @Valid @RequestBody SaveStepRequest request
    ) {
        return DraftStepResponse.from(orchestrator.save(productId, request.customerId(), stepKey, request.answers()));
    }

    @PostMapping("/draft/steps/{stepKey}/confirm")
    public ConfirmationResponse confirm(
            @PathVariable String productId,
            @PathVariable String stepKey,
            @Valid @RequestBody SaveStepRequest request
    ) {
        return ConfirmationResponse.from(
                orchestrator.confirm(productId, request.customerId(), stepKey, request.answers())
        );
    }

    @PostMapping("/draft/ack")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void acknowledge(@PathVariable String productId, @Valid @RequestBody AckRequest request) {
        orchestrator.acknowledge(productId, request.customerId());
    }
}
