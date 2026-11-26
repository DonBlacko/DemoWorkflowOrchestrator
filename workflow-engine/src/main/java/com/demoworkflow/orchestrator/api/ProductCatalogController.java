package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.application.FlowOrchestrator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductCatalogController {

    private final FlowOrchestrator orchestrator;

    public ProductCatalogController(FlowOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @GetMapping
    public List<ProductResponse> products() {
        return orchestrator.products().stream().map(ProductResponse::from).toList();
    }
}
