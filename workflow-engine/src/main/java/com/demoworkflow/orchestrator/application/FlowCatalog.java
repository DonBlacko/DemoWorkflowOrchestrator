package com.demoworkflow.orchestrator.application;

import com.demoworkflow.orchestrator.domain.FlowDefinition;

import java.util.List;
import java.util.Optional;

public interface FlowCatalog {

    Optional<FlowDefinition> find(String productId);

    List<FlowDefinition> findAll();

    void save(FlowDefinition flow);
}
