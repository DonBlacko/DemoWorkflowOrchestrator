package com.demoworkflow.orchestrator.infra.seed;

import com.demoworkflow.orchestrator.application.FlowCatalog;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

@Component
public class FlowSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FlowSeeder.class);

    private final FlowCatalog catalog;
    private final ObjectMapper mapper;

    public FlowSeeder(FlowCatalog catalog, ObjectMapper mapper) {
        this.catalog = catalog;
        this.mapper = mapper;
    }

    @Override
    public void run(org.springframework.boot.ApplicationArguments args) throws Exception {
        var resources = new PathMatchingResourcePatternResolver().getResources("classpath:flows/*.json");
        for (var resource : resources) {
            try (var input = resource.getInputStream()) {
                var flow = FlowFiles.read(input, mapper);
                catalog.save(flow);
                log.info("Flow configuration stored in MongoDB: {}", flow.productId());
            }
        }
    }
}
