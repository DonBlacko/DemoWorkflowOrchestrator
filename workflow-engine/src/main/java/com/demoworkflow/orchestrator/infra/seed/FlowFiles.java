package com.demoworkflow.orchestrator.infra.seed;

import com.demoworkflow.orchestrator.domain.FlowDefinition;
import com.demoworkflow.orchestrator.domain.FlowStep;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FlowFiles {

    private FlowFiles() {
    }

    public static FlowDefinition read(InputStream input, ObjectMapper mapper) throws IOException {
        return toDefinition(mapper.readValue(input, FlowFile.class));
    }

    public static FlowDefinition read(String json, ObjectMapper mapper) throws IOException {
        return toDefinition(mapper.readValue(json, FlowFile.class));
    }

    public static String write(FlowDefinition flow, ObjectMapper mapper) {
        var steps = flow.steps().stream().map(StepFile::from).toList();
        var file = new FlowFile(flow.productId(), flow.name(), flow.attributes(), steps);
        try {
            return mapper.writeValueAsString(file);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("The flow configuration could not be serialized", exception);
        }
    }

    private static FlowDefinition toDefinition(FlowFile file) {
        var steps = file.steps() == null
                ? List.<FlowStep>of()
                : file.steps().stream()
                .map(step -> new FlowStep(step.stepKey(), step.order(), step.formSchema()))
                .toList();
        return new FlowDefinition(file.productId(), file.name(), file.attributes(), steps);
    }

    public record FlowFile(
            String productId,
            String name,
            Map<String, Object> attributes,
            List<StepFile> steps
    ) {
    }

    public record StepFile(String stepKey, int order, Map<String, Object> formSchema) {

        static StepFile from(FlowStep step) {
            return new StepFile(step.stepKey(), step.order(), new LinkedHashMap<>(step.formSchema()));
        }
    }
}
