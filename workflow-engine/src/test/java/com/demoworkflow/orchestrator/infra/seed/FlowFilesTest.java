package com.demoworkflow.orchestrator.infra.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class FlowFilesTest {

    @Test
    void saleFileHasFiveFormJsSteps() throws Exception {
        try (var input = FlowFilesTest.class.getResourceAsStream("/flows/sale.json")) {
            var flow = FlowFiles.read(input, new ObjectMapper());
            assertEquals("sale", flow.productId());
            assertEquals(List.of("customer", "product", "terms", "payment", "confirmation"),
                    flow.steps().stream().map(step -> step.stepKey()).toList());
            assertEquals("web", flow.attributes().get("channel"));
            var components = assertInstanceOf(List.class, flow.first().formSchema().get("components"));
            assertEquals("fullName", ((Map<?, ?>) components.getFirst()).get("key"));
        }
    }
}
