package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.application.Confirmation;
import com.demoworkflow.orchestrator.application.DraftStep;
import com.demoworkflow.orchestrator.application.FlowOrchestrator;
import com.demoworkflow.orchestrator.domain.Draft;
import com.demoworkflow.orchestrator.domain.DraftStatus;
import com.demoworkflow.orchestrator.domain.FlowDefinition;
import com.demoworkflow.orchestrator.domain.FlowStep;
import com.demoworkflow.orchestrator.domain.RequestException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = OrchestratorController.class)
class OrchestratorControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private FlowOrchestrator orchestrator;

    @Test
    void productReturnsTheFormSchema() throws Exception {
        when(orchestrator.product("sale")).thenReturn(new FlowDefinition(
                "sale",
                "Sale",
                Map.of("channel", "web"),
                List.of(new FlowStep("customer", 1, Map.of(
                        "type", "default",
                        "components", List.of(Map.of("key", "fullName", "type", "textfield"))
                )))
        ));

        mvc.perform(get("/api/products/sale"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value("sale"))
                .andExpect(jsonPath("$.steps[0].formSchema.components[0].key").value("fullName"));
    }

    @Test
    void saveDoesNotAdvanceAndConfirmOfTheLastStepStaysPending() throws Exception {
        var draft = draft("payment", DraftStatus.IN_PROGRESS);
        var step = new FlowStep("payment", 4, Map.of(
                "type", "default",
                "components", List.of(Map.of("key", "paymentMethod", "type", "textfield"))
        ));
        when(orchestrator.save("sale", "customer-1", "payment", Map.of("paymentMethod", "card")))
                .thenReturn(new DraftStep(draft, step, Map.of("paymentMethod", "card")));

        mvc.perform(put("/api/products/sale/draft/steps/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"customer-1\",\"answers\":{\"paymentMethod\":\"card\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.draft.currentStepKey").value("payment"))
                .andExpect(jsonPath("$.step.answers.paymentMethod").value("card"))
                .andExpect(jsonPath("$.step.formSchema.components[0].key").value("paymentMethod"));

        var pending = draft("confirmation", DraftStatus.PENDING_CONFIRMATION);
        when(orchestrator.confirm("sale", "customer-1", "confirmation", Map.of("accepted", true)))
                .thenReturn(new Confirmation(pending, null));

        mvc.perform(post("/api/products/sale/draft/steps/confirmation/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"customer-1\",\"answers\":{\"accepted\":true}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingConfirmation").value(true))
                .andExpect(jsonPath("$.draft.status").value("PENDING_CONFIRMATION"));
    }

    @Test
    void missingDraftIs404AndAClosedDraftIs409() throws Exception {
        when(orchestrator.draft("sale", "customer-1")).thenThrow(new RequestException(
                RequestException.Kind.DRAFT_NOT_FOUND,
                "There is no draft for this customer and product."
        ));
        mvc.perform(get("/api/products/sale/draft").param("customerId", "customer-1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DRAFT_NOT_FOUND"));

        doThrow(new RequestException(
                RequestException.Kind.DRAFT_NOT_PENDING,
                "The draft is not pending close yet."
        )).when(orchestrator).acknowledge("sale", "customer-1");
        mvc.perform(post("/api/products/sale/draft/ack")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"customer-1\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DRAFT_NOT_PENDING"));
    }

    private static Draft draft(String stepKey, DraftStatus status) {
        return new Draft(
                "flow-1",
                "sale",
                "customer-1",
                stepKey,
                stepKey,
                status,
                Map.of(),
                Instant.parse("2026-11-27T01:00:00Z")
        );
    }
}
