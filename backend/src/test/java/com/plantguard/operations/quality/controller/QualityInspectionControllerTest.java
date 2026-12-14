package com.plantguard.operations.quality.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.operations.quality.dto.QualityInspectionResponse;
import com.plantguard.operations.quality.entity.InspectionResult;
import com.plantguard.operations.quality.service.QualityInspectionService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(QualityInspectionController.class)
@Import(GlobalExceptionHandler.class)
class QualityInspectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QualityInspectionService qualityInspectionService;

    @Test
    void createInspectionReturns201() throws Exception {
        UUID lineId = UUID.randomUUID();
        UUID inspectionId = UUID.randomUUID();
        QualityInspectionResponse response = new QualityInspectionResponse(
            inspectionId, null, lineId, "LINE-1", null, Instant.now().minusSeconds(10),
            "Bore Diameter", new BigDecimal("10.0500"), "mm",
            new BigDecimal("9.9500"), new BigDecimal("10.0500"),
            20, 0, InspectionResult.PASS, "Within spec", Instant.now()
        );
        when(qualityInspectionService.createInspection(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/quality-inspections")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "productionLineId": "%s",
                      "characteristicName": "Bore Diameter",
                      "measuredValue": 10.0500,
                      "unitOfMeasure": "mm",
                      "lowerSpecLimit": 9.9500,
                      "upperSpecLimit": 10.0500,
                      "sampleSize": 20,
                      "defectiveUnits": 0,
                      "inspectionResult": "PASS"
                    }
                    """.formatted(lineId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.inspectionResult").value("PASS"));
    }
}
