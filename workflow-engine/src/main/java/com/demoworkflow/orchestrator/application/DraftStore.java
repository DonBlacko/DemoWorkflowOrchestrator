package com.demoworkflow.orchestrator.application;

import com.demoworkflow.orchestrator.domain.Draft;

import java.time.Duration;
import java.util.Optional;

public interface DraftStore {

    Optional<Draft> find(String productId, String customerId);

    void save(Draft draft, Duration ttl);

    void delete(String productId, String customerId);
}
