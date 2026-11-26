package com.demoworkflow.orchestrator.domain;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record FlowDefinition(
        String productId,
        String name,
        Map<String, Object> attributes,
        List<FlowStep> steps
) {

    public FlowDefinition {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("productId is empty");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Flow " + productId + " has no name");
        }
        attributes = attributes == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
        if (steps == null || steps.isEmpty()) {
            throw new IllegalArgumentException("Flow " + productId + " has no steps");
        }
        var sorted = steps.stream().sorted(Comparator.comparingInt(FlowStep::order)).toList();
        var keys = new HashSet<String>();
        for (int i = 0; i < sorted.size(); i++) {
            var step = sorted.get(i);
            if (step.order() != i + 1) {
                throw new IllegalArgumentException(
                        "Steps of " + productId + " must be numbered from 1 with no gaps"
                );
            }
            if (!keys.add(step.stepKey())) {
                throw new IllegalArgumentException("duplicate stepKey: " + step.stepKey());
            }
        }
        steps = List.copyOf(sorted);
    }

    public FlowStep first() {
        return steps.getFirst();
    }

    public Optional<FlowStep> findStep(String stepKey) {
        return steps.stream().filter(step -> step.stepKey().equals(stepKey)).findFirst();
    }

    public FlowStep requireStep(String stepKey) {
        return findStep(stepKey).orElseThrow(() -> new RequestException(
                RequestException.Kind.UNKNOWN_STEP,
                "Product " + productId + " has no step " + stepKey
        ));
    }

    public Optional<FlowStep> next(String stepKey) {
        var current = requireStep(stepKey);
        return steps.stream().filter(step -> step.order() == current.order() + 1).findFirst();
    }

    public boolean reached(String furthestStepKey, String stepKey) {
        return requireStep(stepKey).order() <= requireStep(furthestStepKey).order();
    }
}
