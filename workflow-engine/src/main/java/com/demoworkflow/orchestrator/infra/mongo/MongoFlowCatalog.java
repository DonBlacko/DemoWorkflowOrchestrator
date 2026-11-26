package com.demoworkflow.orchestrator.infra.mongo;

import com.demoworkflow.orchestrator.application.FlowCatalog;
import com.demoworkflow.orchestrator.domain.FlowDefinition;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class MongoFlowCatalog implements FlowCatalog {

    static final String COLLECTION = "flowConfigs";

    private final MongoTemplate mongo;
    private final ObjectMapper mapper;

    public MongoFlowCatalog(MongoTemplate mongo, ObjectMapper mapper) {
        this.mongo = mongo;
        this.mapper = mapper;
    }

    @Override
    public Optional<FlowDefinition> find(String productId) {
        var document = mongo.getCollection(COLLECTION).find(Filters.eq("_id", productId)).first();
        if (document == null) {
            return Optional.empty();
        }
        return Optional.of(FlowDocuments.toFlow(document, mapper));
    }

    @Override
    public List<FlowDefinition> findAll() {
        var flows = new ArrayList<FlowDefinition>();
        for (var document : mongo.getCollection(COLLECTION).find()) {
            flows.add(FlowDocuments.toFlow(document, mapper));
        }
        return List.copyOf(flows);
    }

    @Override
    public void save(FlowDefinition flow) {
        mongo.getCollection(COLLECTION).replaceOne(
                Filters.eq("_id", flow.productId()),
                FlowDocuments.toDocument(flow, mapper),
                new ReplaceOptions().upsert(true)
        );
    }
}
