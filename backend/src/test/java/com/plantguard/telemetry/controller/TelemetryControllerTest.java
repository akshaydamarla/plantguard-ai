package com.plantguard.telemetry.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.telemetry.dto.TelemetryResponse;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import com.plantguard.telemetry.service.TelemetryService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TelemetryController.class)
@Import(GlobalExceptionHandler.class)
class TelemetryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TelemetryService telemetryService;

    @Test
    void ingestTelemetryReturns201() throws Exception {
        UUID machineId = UUID.randomUUID();
        UUID telemetryId = UUID.randomUUID();
        Instant recordedAt = Instant.now().minusSeconds(60);

        TelemetryResponse response = new TelemetryResponse(
            telemetryId,
            machineId,
            "M-204",
            recordedAt,
            Instant.now(),
            new BigDecimal("74.50"),
            new BigDecimal("3.210"),
            new BigDecimal("6.50"),
            new BigDecimal("15.20"),
            3600,
            new BigDecimal("11.40"),
            110,
            TelemetrySourceType.SENSOR,
            TelemetryQualityStatus.VALID,
            Map.of("sensor", "A1")
        );

        when(telemetryService.ingestTelemetry(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/telemetry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "machineId": "%s",
                      "recordedAt": "%s",
                      "temperatureC": 74.50,
                      "vibrationMmS": 3.210,
                      "pressureBar": 6.50,
                      "motorCurrentA": 15.20,
                      "spindleSpeedRpm": 3600,
                      "powerKw": 11.40,
                      "outputUnitsPerHour": 110,
                      "sourceType": "SENSOR",
                      "rawPayload": { "sensor": "A1" }
                    }
                    """.formatted(machineId, recordedAt)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.id").value(telemetryId.toString()))
            .andExpect(jsonPath("$.data.qualityStatus").value("VALID"));
    }

    @Test
    void ingestTelemetryRejectsInvalidFieldsAndFutureTimestamp() throws Exception {
        UUID machineId = UUID.randomUUID();
        Instant future = Instant.now().plusSeconds(3600);

        mockMvc.perform(post("/api/v1/telemetry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "machineId": "%s",
                      "recordedAt": "%s",
                      "temperatureC": -1.00,
                      "vibrationMmS": 1.1234
                    }
                    """.formatted(machineId, future)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.fieldErrors.recordedAt").exists())
            .andExpect(jsonPath("$.error.fieldErrors.temperatureC").exists())
            .andExpect(jsonPath("$.error.fieldErrors.vibrationMmS").exists());
    }

    @Test
    void ingestTelemetryRejectsInvalidSourceTypeAndMalformedTimestamp() throws Exception {
        UUID machineId = UUID.randomUUID();
        Instant recordedAt = Instant.now().minusSeconds(60);

        mockMvc.perform(post("/api/v1/telemetry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "machineId": "%s",
                      "recordedAt": "%s",
                      "temperatureC": 70.00,
                      "sourceType": "UNKNOWN_SOURCE"
                    }
                    """.formatted(machineId, recordedAt)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("MALFORMED_REQUEST"));

        mockMvc.perform(post("/api/v1/telemetry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "machineId": "%s",
                      "recordedAt": "not-a-timestamp",
                      "temperatureC": 70.00
                    }
                    """.formatted(machineId)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void ingestTelemetryReturns400OnNoMeasurementsAnd404OnMissingMachineAnd409OnDuplicate() throws Exception {
        UUID machineId = UUID.randomUUID();
        Instant recordedAt = Instant.now().minusSeconds(60);

        when(telemetryService.ingestTelemetry(any()))
            .thenThrow(new InvalidRequestException("Telemetry payload must include at least one measurement"))
            .thenThrow(new ResourceNotFoundException("Machine not found"))
            .thenThrow(new DuplicateResourceException("Duplicate telemetry reading"));

        mockMvc.perform(post("/api/v1/telemetry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "machineId": "%s",
                      "recordedAt": "%s"
                    }
                    """.formatted(machineId, recordedAt)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));

        mockMvc.perform(post("/api/v1/telemetry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "machineId": "%s",
                      "recordedAt": "%s",
                      "temperatureC": 70.00
                    }
                    """.formatted(machineId, recordedAt)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/telemetry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "machineId": "%s",
                      "recordedAt": "%s",
                      "temperatureC": 70.00
                    }
                    """.formatted(machineId, recordedAt)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void getRecentTelemetryReturns200() throws Exception {
        UUID machineId = UUID.randomUUID();
        when(telemetryService.getRecentTelemetry(machineId, 10)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/telemetry/machines/{machineId}", machineId).param("limit", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data").isArray());
    }
}
