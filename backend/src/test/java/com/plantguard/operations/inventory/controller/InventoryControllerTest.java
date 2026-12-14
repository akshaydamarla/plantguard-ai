package com.plantguard.operations.inventory.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.operations.inventory.dto.InventoryItemResponse;
import com.plantguard.operations.inventory.service.InventoryService;
import java.math.BigDecimal;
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

@WebMvcTest(InventoryController.class)
@Import(GlobalExceptionHandler.class)
class InventoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InventoryService inventoryService;

    @Test
    void createAndListInventorySucceed() throws Exception {
        UUID plantId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        InventoryItemResponse response = new InventoryItemResponse(
            itemId, plantId, "PLT-01", "STL-01", "Alloy Steel", "KG",
            new BigDecimal("100.000"), new BigDecimal("20.000"), new BigDecimal("80.000"),
            new BigDecimal("25.000"), "Supplier A", null, Instant.now()
        );
        when(inventoryService.createInventoryItem(any())).thenReturn(response);
        when(inventoryService.getInventoryItems(plantId)).thenReturn(List.of(response));

        mockMvc.perform(post("/api/v1/inventory")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "plantId": "%s",
                      "materialCode": "STL-01",
                      "materialName": "Alloy Steel",
                      "unitOfMeasure": "KG",
                      "onHandQuantity": 100.000,
                      "reservedQuantity": 20.000,
                      "reorderLevel": 25.000
                    }
                    """.formatted(plantId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.availableQuantity").value(80.0));

        mockMvc.perform(get("/api/v1/inventory").param("plantId", plantId.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].materialCode").value("STL-01"));
    }
}
