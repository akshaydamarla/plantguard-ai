package com.plantguard.production.controller;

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
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.production.dto.ProductionLineResponse;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.service.ProductionLineService;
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

@WebMvcTest(ProductionLineController.class)
@Import(GlobalExceptionHandler.class)
class ProductionLineControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductionLineService productionLineService;

    @Test
    void createListFilterGetAndUpdateProductionLineSucceed() throws Exception {
        UUID plantId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        ProductionLineResponse response = new ProductionLineResponse(
            lineId,
            plantId,
            "PLT-01",
            "LINE-1",
            "CNC Line 1",
            ProductionLineStatus.RUNNING,
            120,
            Instant.now(),
            Instant.now()
        );

        when(productionLineService.createProductionLine(any())).thenReturn(response);
        when(productionLineService.getProductionLines(null)).thenReturn(List.of(response));
        when(productionLineService.getProductionLines(plantId)).thenReturn(List.of(response));
        when(productionLineService.getProductionLineById(lineId)).thenReturn(response);
        when(productionLineService.updateProductionLine(eq(lineId), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/production-lines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "plantId": "%s",
                      "code": "LINE-1",
                      "name": "CNC Line 1",
                      "status": "RUNNING",
                      "targetOutputPerHour": 120
                    }
                    """.formatted(plantId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.id").value(lineId.toString()))
            .andExpect(jsonPath("$.data.plantId").value(plantId.toString()));

        mockMvc.perform(get("/api/v1/production-lines"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].code").value("LINE-1"));

        mockMvc.perform(get("/api/v1/production-lines").param("plantId", plantId.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].plantCode").value("PLT-01"));

        mockMvc.perform(get("/api/v1/production-lines/{id}", lineId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(lineId.toString()));

        mockMvc.perform(put("/api/v1/production-lines/{id}", lineId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "CNC Line 1",
                      "status": "RUNNING",
                      "targetOutputPerHour": 120
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.targetOutputPerHour").value(120));
    }

    @Test
    void createProductionLineReturns400OnValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/production-lines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "",
                      "name": "Line",
                      "targetOutputPerHour": -5
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.fieldErrors.plantId").exists())
            .andExpect(jsonPath("$.error.fieldErrors.code").exists())
            .andExpect(jsonPath("$.error.fieldErrors.targetOutputPerHour").exists());
    }

    @Test
    void createProductionLineReturns404WhenPlantMissing() throws Exception {
        UUID missingPlantId = UUID.randomUUID();
        when(productionLineService.createProductionLine(any()))
            .thenThrow(new ResourceNotFoundException("Plant not found with id: " + missingPlantId));

        mockMvc.perform(post("/api/v1/production-lines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "plantId": "%s",
                      "code": "LINE-1",
                      "name": "CNC Line 1"
                    }
                    """.formatted(missingPlantId)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void createProductionLineReturns409OnDuplicateCode() throws Exception {
        UUID plantId = UUID.randomUUID();
        when(productionLineService.createProductionLine(any()))
            .thenThrow(new DuplicateResourceException("Production line already exists"));

        mockMvc.perform(post("/api/v1/production-lines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "plantId": "%s",
                      "code": "LINE-1",
                      "name": "CNC Line 1"
                    }
                    """.formatted(plantId)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void getProductionLineReturns400OnInvalidUuid() throws Exception {
        mockMvc.perform(get("/api/v1/production-lines/{id}", "bad-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_PARAMETER"));
    }
}
