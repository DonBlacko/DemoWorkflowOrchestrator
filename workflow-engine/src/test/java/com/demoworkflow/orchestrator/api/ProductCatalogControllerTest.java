package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.application.FlowOrchestrator;
import com.demoworkflow.orchestrator.domain.FlowDefinition;
import com.demoworkflow.orchestrator.domain.FlowStep;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProductCatalogController.class)
class ProductCatalogControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private FlowOrchestrator orchestrator;

    @Test
    void listsTheFlowsStoredInTheCatalog() throws Exception {
        when(orchestrator.products()).thenReturn(List.of(
                flow("sale", "Sale"),
                flow("claim", "Claim")
        ));

        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].productId").value("sale"))
                .andExpect(jsonPath("$[1].steps[0].stepKey").value("start"));
    }

    private static FlowDefinition flow(String productId, String name) {
        return new FlowDefinition(productId, name, Map.of("channel", "web"), List.of(
                new FlowStep("start", 1, Map.of(
                        "type", "default",
                        "components", List.of(Map.of("key", "fullName", "type", "textfield"))
                ))
        ));
    }
}
