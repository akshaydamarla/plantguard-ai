package com.plantguard.incident.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.incident.dto.IncidentResponse;
import com.plantguard.incident.entity.IncidentStatus;
import com.plantguard.incident.service.IncidentService;
import com.plantguard.risk.entity.RiskSeverity;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(IncidentController.class)
@Import(GlobalExceptionHandler.class)
class IncidentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IncidentService incidentService;

    @Test
    void createTriageApproveAndResolveReturnExpectedStatuses() throws Exception {
        UUID incidentId = UUID.randomUUID();
        UUID plantId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();

        IncidentResponse detected = new IncidentResponse(
            incidentId, plantId, lineId, null, null, "High Temp", "Desc",
            RiskSeverity.HIGH, IncidentStatus.DETECTED, null, null, null, null, null, null, null, Instant.now(), Instant.now()
        );
        IncidentResponse approved = new IncidentResponse(
            incidentId, plantId, lineId, null, null, "High Temp", "Desc",
            RiskSeverity.HIGH, IncidentStatus.APPROVED, "Tech-1", "Checked", "Mgr-1", Instant.now(), null, null, null, Instant.now(), Instant.now()
        );

        when(incidentService.createIncident(any())).thenReturn(detected);
        when(incidentService.decideApproval(eq(incidentId), any())).thenReturn(approved);
        when(incidentService.resolveIncident(eq(incidentId), any()))
            .thenThrow(new InvalidRequestException("Incident must be APPROVED before resolution"));

        mockMvc.perform(post("/api/v1/incidents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "productionLineId": "%s",
                      "title": "High Temp",
                      "description": "Desc",
                      "severity": "HIGH"
                    }
                    """.formatted(lineId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("DETECTED"));

        mockMvc.perform(post("/api/v1/incidents/{id}/approval", incidentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "approved": true,
                      "managerName": "Mgr-1",
                      "notes": "Proceed"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/incidents/{id}/resolve", incidentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "resolvedBy": "Tech-1",
                      "resolutionNotes": "Replaced bearing"
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    }
}
