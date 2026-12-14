package com.plantguard.production.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.production.dto.ProductionOrderResponse;
import com.plantguard.production.entity.ProductionOrderStatus;
import com.plantguard.production.service.ProductionOrderService;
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

@WebMvcTest(ProductionOrderController.class)
@Import(GlobalExceptionHandler.class)
class ProductionOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductionOrderService productionOrderService;

    @Test
    void createAndListOrdersSucceed() throws Exception {
        UUID plantId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Instant dueAt = Instant.now().plusSeconds(7200);

        ProductionOrderResponse response = new ProductionOrderResponse(
            orderId, plantId, lineId, "LINE-2", "ORD-408", "GEAR-10", "Gear",
            100, 20, (short) 1, ProductionOrderStatus.IN_PROGRESS,
            dueAt, Instant.now(), null, new BigDecimal("18500.00"), "USD", Instant.now(), Instant.now()
        );
        when(productionOrderService.createOrder(any())).thenReturn(response);
        when(productionOrderService.getOrders(null, lineId)).thenReturn(List.of(response));

        mockMvc.perform(post("/api/v1/production-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "plantId": "%s",
                      "productionLineId": "%s",
                      "orderNumber": "ORD-408",
                      "productCode": "GEAR-10",
                      "plannedQuantity": 100,
                      "priority": 1,
                      "dueAt": "%s",
                      "orderValueAmount": 18500.00,
                      "currencyCode": "USD"
                    }
                    """.formatted(plantId, lineId, dueAt)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.orderNumber").value("ORD-408"));

        mockMvc.perform(get("/api/v1/production-orders").param("productionLineId", lineId.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(orderId.toString()));
    }
}
