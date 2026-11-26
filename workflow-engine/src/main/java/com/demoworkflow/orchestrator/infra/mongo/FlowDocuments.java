package com.demoworkflow.orchestrator.infra.mongo;

import com.demoworkflow.orchestrator.domain.FlowDefinition;
import com.demoworkflow.orchestrator.infra.seed.FlowFiles;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;

final class FlowDocuments {

    private static final JsonWriterSettings RELAXED = JsonWriterSettings.builder()
            .outputMode(JsonMode.RELAXED)
            .build();

    private FlowDocuments() {
    }

    static Document toDocument(FlowDefinition flow, ObjectMapper mapper) {
        var document = Document.parse(FlowFiles.write(flow, mapper));
        document.put("_id", flow.productId());
        return document;
    }

    static FlowDefinition toFlow(Document document, ObjectMapper mapper) {
        var copy = new Document(document);
        copy.remove("_id");
        try {
            return FlowFiles.read(copy.toJson(RELAXED), mapper);
        } catch (Exception exception) {
            throw new IllegalStateException("The flow configuration stored in MongoDB cannot be read", exception);
        }
    }
}
