package com.demoworkflow.orchestrator.infra.mongo;

import com.demoworkflow.orchestrator.infra.seed.FlowFiles;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlowDocumentsTest {

    @Test
    void roundTripKeepsTheFormSchema() throws Exception {
        var mapper = new ObjectMapper();
        try (var input = FlowDocumentsTest.class.getResourceAsStream("/flows/sale.json")) {
            var flow = FlowFiles.read(input, mapper);
            var restored = FlowDocuments.toFlow(FlowDocuments.toDocument(flow, mapper), mapper);
            assertEquals(flow.productId(), restored.productId());
            assertEquals(flow.steps().size(), restored.steps().size());
            assertEquals(flow.first().formSchema(), restored.first().formSchema());
            assertEquals(flow.attributes(), restored.attributes());
        }
    }
}
