package com.demoworkflow.orchestrator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "orchestrator")
public record OrchestratorProperties(Duration draftTtl) {

    public OrchestratorProperties {
        if (draftTtl == null || draftTtl.isZero() || draftTtl.isNegative()) {
            throw new IllegalArgumentException("orchestrator.draft-ttl must be a positive duration");
        }
    }
}
