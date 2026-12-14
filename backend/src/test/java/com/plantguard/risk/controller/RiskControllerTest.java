package com.plantguard.risk.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.risk.dto.PlantRiskSummaryResponse;
import com.plantguard.risk.dto.RiskAssessmentResponse;
import com.plantguard.risk.dto.RiskFactorResponse;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.risk.entity.RiskType;
import com.plantguard.risk.service.RiskAssessmentService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RiskController.class)
@Import(GlobalExceptionHandler.class)
class RiskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RiskAssessmentService riskAssessmentService;

    @Test
    void evaluateMachineRiskAndGetSummaryReturnExpectedPayloads() throws Exception {
        UUID plantId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        UUID machineId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();

        RiskAssessmentResponse response = new RiskAssessmentResponse(
            assessmentId, plantId, lineId, "LINE-2", machineId, "M-204",
            (short) 65, RiskSeverity.HIGH, RiskType.MACHINE_DRIFT, new BigDecimal("18500.00"),
            "Vibration exceeded critical threshold (+25 pts)", Instant.now(),
            List.of(new RiskFactorResponse(UUID.randomUUID(), "TELEMETRY", (short) 25, "High vibration", "7.1 mm/s"))
        );

        when(riskAssessmentService.evaluateMachineRisk(machineId)).thenReturn(response);
        when(riskAssessmentService.getPlantRiskSummary(plantId)).thenReturn(
            new PlantRiskSummaryResponse(plantId, "PLT-01", 35, new BigDecimal("18500.00"), 1, List.of(response))
        );

        mockMvc.perform(post("/api/v1/risk/evaluate/machines/{machineId}", machineId))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.riskScore").value(65))
            .andExpect(jsonPath("$.data.severity").value("HIGH"))
            .andExpect(jsonPath("$.data.factors[0].category").value("TELEMETRY"));

        mockMvc.perform(get("/api/v1/risk/plants/{plantId}/summary", plantId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.plantHealthScore").value(35))
            .andExpect(jsonPath("$.data.highOrCriticalLinesCount").value(1));
    }

    @Test
    void evaluateMissingMachineReturns404() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(riskAssessmentService.evaluateMachineRisk(missingId))
            .thenThrow(new ResourceNotFoundException("Machine not found"));

        mockMvc.perform(post("/api/v1/risk/evaluate/machines/{machineId}", missingId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
    }
}
