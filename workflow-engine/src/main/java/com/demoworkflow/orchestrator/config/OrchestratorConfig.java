package com.demoworkflow.orchestrator.config;

import com.demoworkflow.orchestrator.application.DraftStore;
import com.demoworkflow.orchestrator.application.FlowCatalog;
import com.demoworkflow.orchestrator.application.FlowOrchestrator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class OrchestratorConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    FlowOrchestrator flowOrchestrator(
            FlowCatalog flows,
            DraftStore drafts,
            Clock clock,
            OrchestratorProperties properties
    ) {
        return new FlowOrchestrator(flows, drafts, clock, properties.draftTtl());
    }
}
