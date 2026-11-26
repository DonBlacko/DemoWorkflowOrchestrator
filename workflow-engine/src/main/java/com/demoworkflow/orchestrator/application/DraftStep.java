package com.demoworkflow.orchestrator.application;

import com.demoworkflow.orchestrator.domain.Draft;
import com.demoworkflow.orchestrator.domain.FlowStep;

import java.util.Map;

public record DraftStep(Draft draft, FlowStep step, Map<String, Object> answers) {
}
