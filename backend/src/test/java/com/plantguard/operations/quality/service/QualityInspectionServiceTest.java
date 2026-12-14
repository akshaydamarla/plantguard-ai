package com.plantguard.operations.quality.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.operations.quality.dto.CreateQualityInspectionRequest;
import com.plantguard.operations.quality.dto.QualityInspectionResponse;
import com.plantguard.operations.quality.entity.InspectionResult;
import com.plantguard.operations.quality.entity.QualityInspection;
import com.plantguard.operations.quality.repository.QualityInspectionRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.production.repository.ProductionOrderRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class QualityInspectionServiceTest {

    @Mock
    private QualityInspectionRepository qualityInspectionRepository;
    @Mock
    private ProductionLineRepository productionLineRepository;
    @Mock
    private ProductionOrderRepository productionOrderRepository;
    @Mock
    private MachineRepository machineRepository;

    @InjectMocks
    private QualityInspectionService qualityInspectionService;

    @Test
    void createInspectionRejectsDefectsExceedingSampleSize() {
        assertThatThrownBy(() ->
            qualityInspectionService.createInspection(new CreateQualityInspectionRequest(
                null, UUID.randomUUID(), null, Instant.now().minusSeconds(10),
                "Bore Diameter", new BigDecimal("10.0500"), "mm",
                new BigDecimal("9.9500"), new BigDecimal("10.0500"),
                10, 11, InspectionResult.FAIL, null
            ))
        ).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void createInspectionPersistsNormalizedPrecision() {
        UUID lineId = UUID.randomUUID();
        Plant plant = new Plant("PLT-1", "Plant 1", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", UUID.randomUUID());
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line 1", ProductionLineStatus.RUNNING, 100);
        ReflectionTestUtils.setField(line, "id", lineId);

        when(productionLineRepository.findById(lineId)).thenReturn(Optional.of(line));
        when(qualityInspectionRepository.save(any(QualityInspection.class))).thenAnswer(inv -> {
            QualityInspection saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        QualityInspectionResponse response = qualityInspectionService.createInspection(new CreateQualityInspectionRequest(
            null, lineId, null, Instant.now().minusSeconds(10),
            "Bore Diameter", new BigDecimal("10.12"), "mm",
            new BigDecimal("10.00"), new BigDecimal("10.20"),
            50, 2, InspectionResult.WARNING, "Minor drift"
        ));

        assertThat(response.measuredValue()).isEqualByComparingTo("10.1200");
        assertThat(response.inspectionResult()).isEqualTo(InspectionResult.WARNING);
    }
}
