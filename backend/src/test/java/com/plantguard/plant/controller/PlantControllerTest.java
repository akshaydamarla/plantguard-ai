package com.plantguard.plant.controller;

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
import com.plantguard.plant.dto.PlantResponse;
import com.plantguard.plant.service.PlantService;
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

@WebMvcTest(PlantController.class)
@Import(GlobalExceptionHandler.class)
class PlantControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlantService plantService;

    @Test
    void createPlantReturns201() throws Exception {
        UUID plantId = UUID.randomUUID();
        PlantResponse response = new PlantResponse(
            plantId,
            "PLT-01",
            "Pune Plant",
            "Pune",
            "Asia/Kolkata",
            Instant.now(),
            Instant.now()
        );
        when(plantService.createPlant(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/plants")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "PLT-01",
                      "name": "Pune Plant",
                      "location": "Pune",
                      "timezone": "Asia/Kolkata"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.id").value(plantId.toString()))
            .andExpect(jsonPath("$.data.code").value("PLT-01"));
    }

    @Test
    void getAndListAndUpdatePlantReturn200() throws Exception {
        UUID plantId = UUID.randomUUID();
        PlantResponse response = new PlantResponse(
            plantId,
            "PLT-01",
            "Pune Plant Updated",
            "Pune",
            "Asia/Kolkata",
            Instant.now(),
            Instant.now()
        );
        when(plantService.getAllPlants()).thenReturn(List.of(response));
        when(plantService.getPlantById(plantId)).thenReturn(response);
        when(plantService.getPlantByCode("PLT-01")).thenReturn(response);
        when(plantService.updatePlant(eq(plantId), any())).thenReturn(response);

        mockMvc.perform(get("/api/v1/plants"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data[0].code").value("PLT-01"));

        mockMvc.perform(get("/api/v1/plants/{id}", plantId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(plantId.toString()));

        mockMvc.perform(get("/api/v1/plants/code/{code}", "PLT-01"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.code").value("PLT-01"));

        mockMvc.perform(put("/api/v1/plants/{id}", plantId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Pune Plant Updated",
                      "location": "Pune",
                      "timezone": "Asia/Kolkata"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.name").value("Pune Plant Updated"));
    }

    @Test
    void createPlantReturns400OnValidationFailure() throws Exception {
        mockMvc.perform(post("/api/v1/plants")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "",
                      "name": ""
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.fieldErrors.code").exists())
            .andExpect(jsonPath("$.error.fieldErrors.name").exists());
    }

    @Test
    void createPlantReturns400OnMalformedJson() throws Exception {
        mockMvc.perform(post("/api/v1/plants")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ invalid json"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void getPlantReturns400OnInvalidUuid() throws Exception {
        mockMvc.perform(get("/api/v1/plants/{id}", "not-a-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_PARAMETER"));
    }

    @Test
    void getPlantReturns404WhenMissing() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(plantService.getPlantById(missingId))
            .thenThrow(new ResourceNotFoundException("Plant not found with id: " + missingId));

        mockMvc.perform(get("/api/v1/plants/{id}", missingId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void createPlantReturns409OnDuplicateCode() throws Exception {
        when(plantService.createPlant(any()))
            .thenThrow(new DuplicateResourceException("Plant already exists with code: PLT-01"));

        mockMvc.perform(post("/api/v1/plants")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "PLT-01",
                      "name": "Pune Plant"
                    }
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void unexpectedExceptionReturns500WithoutLeakingDetails() throws Exception {
        when(plantService.getAllPlants()).thenThrow(new RuntimeException("secret internal cause"));

        mockMvc.perform(get("/api/v1/plants"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"))
            .andExpect(jsonPath("$.error.message").value("An unexpected internal error occurred"));
    }
}
