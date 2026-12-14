package com.plantguard;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.integration.ai.AIServiceClient;
import com.plantguard.integration.ai.dto.FastApiPlaybookResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EndToEndDisruptionWorkflowTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockitoBean
    private AIServiceClient aiServiceClient;

    @Test
    void fullHttpWorkflowFromPlantSetupThroughTelemetryRiskAiApprovalAndResolution() throws Exception {
        String plantId = extractId(mockMvc.perform(post("/api/v1/plants")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "PLT-E2E-1",
                      "name": "Pune E2E Plant",
                      "location": "Pune",
                      "timezone": "Asia/Kolkata"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn());

        String lineId = extractId(mockMvc.perform(post("/api/v1/production-lines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "plantId": "%s",
                      "code": "LINE-E2E-1",
                      "name": "CNC Line 1",
                      "status": "RUNNING",
                      "targetOutputPerHour": 100
                    }
                    """.formatted(plantId)))
            .andExpect(status().isCreated())
            .andReturn());

        String machineId = extractId(mockMvc.perform(post("/api/v1/machines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "productionLineId": "%s",
                      "code": "M-E2E-204",
                      "name": "CNC Spindle 204",
                      "machineType": "CNC_MILL",
                      "status": "RUNNING",
                      "criticalityLevel": 5
                    }
                    """.formatted(lineId)))
            .andExpect(status().isCreated())
            .andReturn());

        mockMvc.perform(post("/api/v1/telemetry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "machineId": "%s",
                      "recordedAt": "%s",
                      "temperatureC": 95.5,
                      "vibrationMmS": 7.25,
                      "outputUnitsPerHour": 60,
                      "sourceType": "SIMULATOR"
                    }
                    """.formatted(machineId, Instant.now().minusSeconds(15))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.qualityStatus").value("VALID"));

        String assessmentId = extractId(mockMvc.perform(post("/api/v1/risk/evaluate/machines/{machineId}", machineId))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.severity").value("HIGH"))
            .andReturn());

        String alertId = extractId(mockMvc.perform(post("/api/v1/alerts/from-assessment/{assessmentId}", assessmentId))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("OPEN"))
            .andReturn());

        String incidentId = extractId(mockMvc.perform(post("/api/v1/incidents/from-alert/{alertId}", alertId)
                .param("reportedBy", "E2E-TEST"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("DETECTED"))
            .andReturn());

        mockMvc.perform(post("/api/v1/incidents/{id}/triage", incidentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "assignedTo": "Maint-Lead",
                      "investigationNotes": "Confirmed spindle bearing overheating",
                      "actor": "Shift-Supervisor"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("TRIAGED"));

        when(aiServiceClient.generatePlaybook(any())).thenReturn(new FastApiPlaybookResponse(
            "Spindle bearing thermal drift on M-E2E-204",
            List.of("Bearing lubrication starvation"),
            List.of("Unplanned downtime within 60 mins"),
            List.of("Throttle feed rate and schedule bearing swap"),
            "Prevents unplanned spindle seizure"
        ));

        mockMvc.perform(post("/api/v1/ai/incidents/{id}/playbook", incidentId))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.advisoryOnly").value(true));

        MvcResult mitigationsResult = mockMvc.perform(get("/api/v1/incidents/{id}/mitigations", incidentId))
            .andExpect(status().isOk())
            .andReturn();
        String mitigationId = objectMapper.readTree(mitigationsResult.getResponse().getContentAsString())
            .path("data").get(0).path("id").asString();

        mockMvc.perform(post("/api/v1/incidents/{id}/approval", incidentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "approved": true,
                      "mitigationActionId": "%s",
                      "managerName": "Plant-Manager",
                      "notes": "Approved maintenance intervention"
                    }
                    """.formatted(mitigationId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"));

        String workOrderId = extractId(mockMvc.perform(post("/api/v1/work-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "incidentId": "%s",
                      "orderCode": "WO-E2E-1",
                      "title": "Swap spindle bearing",
                      "instructions": "Inspect and replace spindle bearing",
                      "assignedTo": "Tech-1"
                    }
                    """.formatted(incidentId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"))
            .andReturn());

        mockMvc.perform(post("/api/v1/work-orders/{id}/approval", workOrderId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "approved": true,
                      "managerName": "Plant-Manager"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/work-orders/{id}/start", workOrderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/v1/work-orders/{id}/complete", workOrderId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "completionNotes": "Bearing swapped and tested"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        mockMvc.perform(post("/api/v1/incidents/{id}/resolve", incidentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "resolvedBy": "Maint-Lead",
                      "resolutionNotes": "Verified normal thermal profile after bearing replacement"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        mockMvc.perform(get("/api/v1/risk/plants/{plantId}/summary", plantId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.highOrCriticalLinesCount").value(1));
    }

    private String extractId(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("id").asString();
    }
}
