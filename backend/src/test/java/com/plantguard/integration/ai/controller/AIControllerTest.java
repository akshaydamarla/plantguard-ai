package com.plantguard.integration.ai.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.AIServiceException;
import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.integration.ai.dto.IncidentPlaybookResponse;
import com.plantguard.integration.ai.dto.ShiftNoteExtractionResponse;
import com.plantguard.integration.ai.service.AIService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AIController.class)
@Import(GlobalExceptionHandler.class)
class AIControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AIService aiService;

    @Test
    void extractNoteAndGeneratePlaybookReturn201() throws Exception {
        UUID noteId = UUID.randomUUID();
        UUID incidentId = UUID.randomUUID();

        when(aiService.extractShiftNote(noteId)).thenReturn(new ShiftNoteExtractionResponse(
            UUID.randomUUID(), noteId, "CNC 101", "Vibrating", "MEDIUM", Instant.now()
        ));
        when(aiService.generateIncidentPlaybook(incidentId)).thenReturn(new IncidentPlaybookResponse(
            UUID.randomUUID(), incidentId, "Summary", List.of("Hypothesis"), List.of("Scenario"),
            List.of("Mitigation"), "Impact", true, Instant.now()
        ));

        mockMvc.perform(post("/api/v1/ai/shift-notes/{noteId}/extract", noteId))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.asset").value("CNC 101"));

        mockMvc.perform(post("/api/v1/ai/incidents/{incidentId}/playbook", incidentId))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.advisoryOnly").value(true));
    }

    @Test
    void returns504WhenAiServiceTimesOut() throws Exception {
        UUID noteId = UUID.randomUUID();
        when(aiService.extractShiftNote(noteId))
            .thenThrow(new AIServiceException("AI service request timed out", HttpStatus.GATEWAY_TIMEOUT));

        mockMvc.perform(post("/api/v1/ai/shift-notes/{noteId}/extract", noteId))
            .andExpect(status().isGatewayTimeout())
            .andExpect(jsonPath("$.error.code").value("AI_SERVICE_ERROR"));
    }
}
