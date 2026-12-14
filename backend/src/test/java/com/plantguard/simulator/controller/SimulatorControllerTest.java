package com.plantguard.simulator.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.simulator.SimulationScenario;
import com.plantguard.simulator.dto.SimulationResultResponse;
import com.plantguard.simulator.dto.SimulatorStatusResponse;
import com.plantguard.simulator.service.PlantSimulatorService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SimulatorController.class)
@Import(GlobalExceptionHandler.class)
class SimulatorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlantSimulatorService simulatorService;

    @Test
    void statusAndRunReturn200WhenEnabled() throws Exception {
        when(simulatorService.getStatus()).thenReturn(new SimulatorStatusResponse(true, false, 42L, 10000L));
        when(simulatorService.runSimulationStep(any())).thenReturn(new SimulationResultResponse(
            SimulationScenario.ABNORMAL_TELEMETRY, Instant.now(), 2, 3, 3, 0, 0, List.of(UUID.randomUUID()), "ok"
        ));

        mockMvc.perform(get("/api/v1/simulator/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.enabled").value(true));

        mockMvc.perform(post("/api/v1/simulator/run")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "scenario": "ABNORMAL_TELEMETRY"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.scenario").value("ABNORMAL_TELEMETRY"))
            .andExpect(jsonPath("$.data.telemetryRecordsCreated").value(3));
    }

    @Test
    void runReturns400WhenSimulatorDisabled() throws Exception {
        when(simulatorService.runSimulationStep(any()))
            .thenThrow(new InvalidRequestException("Plant simulator is disabled"));

        mockMvc.perform(post("/api/v1/simulator/run")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "scenario": "NORMAL"
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    }
}
