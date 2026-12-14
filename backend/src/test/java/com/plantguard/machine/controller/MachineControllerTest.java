package com.plantguard.machine.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.machine.dto.MachineResponse;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.service.MachineService;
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

@WebMvcTest(MachineController.class)
@Import(GlobalExceptionHandler.class)
class MachineControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MachineService machineService;

    @Test
    void createListFilterGetAndUpdateMachineSucceed() throws Exception {
        UUID lineId = UUID.randomUUID();
        UUID machineId = UUID.randomUUID();
        MachineResponse response = new MachineResponse(
            machineId,
            lineId,
            "LINE-2",
            "M-204",
            "CNC Spindle #4",
            "CNC_MILL",
            MachineStatus.RUNNING,
            (short) 5,
            Instant.now(),
            Instant.now()
        );

        when(machineService.createMachine(any())).thenReturn(response);
        when(machineService.getMachines(null)).thenReturn(List.of(response));
        when(machineService.getMachines(lineId)).thenReturn(List.of(response));
        when(machineService.getMachineById(machineId)).thenReturn(response);
        when(machineService.updateMachine(eq(machineId), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/machines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "productionLineId": "%s",
                      "code": "M-204",
                      "name": "CNC Spindle #4",
                      "machineType": "CNC_MILL",
                      "status": "RUNNING",
                      "criticalityLevel": 5
                    }
                    """.formatted(lineId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.id").value(machineId.toString()))
            .andExpect(jsonPath("$.data.code").value("M-204"));

        mockMvc.perform(get("/api/v1/machines"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].code").value("M-204"));

        mockMvc.perform(get("/api/v1/machines").param("productionLineId", lineId.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].productionLineCode").value("LINE-2"));

        mockMvc.perform(get("/api/v1/machines/{id}", machineId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(machineId.toString()));

        mockMvc.perform(put("/api/v1/machines/{id}", machineId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "CNC Spindle #4",
                      "machineType": "CNC_MILL",
                      "status": "RUNNING",
                      "criticalityLevel": 5
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.criticalityLevel").value(5));
    }

    @Test
    void createMachineReturns400WhenCriticalityOutOfRange() throws Exception {
        UUID lineId = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/machines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "productionLineId": "%s",
                      "code": "M-204",
                      "name": "CNC",
                      "criticalityLevel": 9
                    }
                    """.formatted(lineId)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.fieldErrors.criticalityLevel").exists());
    }

    @Test
    void updateMachineReturns400OnInvalidPlantRelationship() throws Exception {
        UUID machineId = UUID.randomUUID();
        UUID otherPlantLineId = UUID.randomUUID();
        when(machineService.updateMachine(eq(machineId), any()))
            .thenThrow(new InvalidRequestException("Cannot reassign machine to a production line belonging to a different plant"));

        mockMvc.perform(put("/api/v1/machines/{id}", machineId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "productionLineId": "%s",
                      "name": "CNC",
                      "status": "RUNNING",
                      "criticalityLevel": 4
                    }
                    """.formatted(otherPlantLineId)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    }

    @Test
    void createMachineReturns404WhenLineMissing() throws Exception {
        UUID lineId = UUID.randomUUID();
        when(machineService.createMachine(any()))
            .thenThrow(new ResourceNotFoundException("Production line not found with id: " + lineId));

        mockMvc.perform(post("/api/v1/machines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "productionLineId": "%s",
                      "code": "M-204",
                      "name": "CNC"
                    }
                    """.formatted(lineId)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void createMachineReturns409OnDuplicateCode() throws Exception {
        UUID lineId = UUID.randomUUID();
        when(machineService.createMachine(any()))
            .thenThrow(new DuplicateResourceException("Machine already exists"));

        mockMvc.perform(post("/api/v1/machines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "productionLineId": "%s",
                      "code": "M-204",
                      "name": "CNC"
                    }
                    """.formatted(lineId)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void createMachineReturns400OnInvalidEnumValue() throws Exception {
        UUID lineId = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/machines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "productionLineId": "%s",
                      "code": "M-204",
                      "name": "CNC",
                      "status": "INVALID_ENUM"
                    }
                    """.formatted(lineId)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("MALFORMED_REQUEST"));
    }
}
