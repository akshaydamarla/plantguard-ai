package com.plantguard.production.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.dto.CreateProductionLineRequest;
import com.plantguard.production.dto.ProductionLineResponse;
import com.plantguard.production.dto.UpdateProductionLineRequest;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ProductionLineServiceTest {

    @Mock
    private ProductionLineRepository productionLineRepository;

    @Mock
    private PlantRepository plantRepository;

    @InjectMocks
    private ProductionLineService productionLineService;

    @Test
    void createProductionLineDefaultsStatusAndTargetOutput() {
        UUID plantId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        Plant plant = new Plant("PLT-01", "Pune Plant", "Pune", "Asia/Kolkata");
        ReflectionTestUtils.setField(plant, "id", plantId);

        when(plantRepository.findById(plantId)).thenReturn(Optional.of(plant));
        when(productionLineRepository.existsByPlantIdAndCode(plantId, "LINE-1")).thenReturn(false);
        when(productionLineRepository.save(any(ProductionLine.class))).thenAnswer(inv -> {
            ProductionLine saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", lineId);
            return saved;
        });

        ProductionLineResponse response = productionLineService.createProductionLine(
            new CreateProductionLineRequest(plantId, " LINE-1 ", " Assembly Line 1 ", null, null)
        );

        assertThat(response.id()).isEqualTo(lineId);
        assertThat(response.plantId()).isEqualTo(plantId);
        assertThat(response.plantCode()).isEqualTo("PLT-01");
        assertThat(response.code()).isEqualTo("LINE-1");
        assertThat(response.status()).isEqualTo(ProductionLineStatus.IDLE);
        assertThat(response.targetOutputPerHour()).isEqualTo(0);
    }

    @Test
    void createProductionLineThrowsNotFoundWhenPlantMissing() {
        UUID missingPlantId = UUID.randomUUID();
        when(plantRepository.findById(missingPlantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            productionLineService.createProductionLine(
                new CreateProductionLineRequest(missingPlantId, "LINE-1", "Assembly", null, 100)
            )
        ).isInstanceOf(ResourceNotFoundException.class);

        verify(productionLineRepository, never()).save(any());
    }

    @Test
    void createProductionLineThrowsDuplicateWhenCodeExistsInPlant() {
        UUID plantId = UUID.randomUUID();
        Plant plant = new Plant("PLT-01", "Pune Plant", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", plantId);

        when(plantRepository.findById(plantId)).thenReturn(Optional.of(plant));
        when(productionLineRepository.existsByPlantIdAndCode(plantId, "LINE-1")).thenReturn(true);

        assertThatThrownBy(() ->
            productionLineService.createProductionLine(
                new CreateProductionLineRequest(plantId, "LINE-1", "Assembly", ProductionLineStatus.RUNNING, 120)
            )
        ).isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void getProductionLinesByPlantThrowsNotFoundWhenPlantDoesNotExist() {
        UUID missingPlantId = UUID.randomUUID();
        when(plantRepository.existsById(missingPlantId)).thenReturn(false);

        assertThatThrownBy(() -> productionLineService.getProductionLines(missingPlantId))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getAndUpdateProductionLineSucceed() {
        UUID plantId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        Plant plant = new Plant("PLT-01", "Pune Plant", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", plantId);

        ProductionLine line = new ProductionLine(plant, "LINE-1", "Old Line", ProductionLineStatus.IDLE, 80);
        ReflectionTestUtils.setField(line, "id", lineId);

        when(plantRepository.existsById(plantId)).thenReturn(true);
        when(productionLineRepository.findByPlantId(plantId)).thenReturn(List.of(line));
        when(productionLineRepository.findById(lineId)).thenReturn(Optional.of(line));
        when(productionLineRepository.save(line)).thenReturn(line);

        assertThat(productionLineService.getProductionLines(plantId)).hasSize(1);

        ProductionLineResponse updated = productionLineService.updateProductionLine(
            lineId,
            new UpdateProductionLineRequest(" CNC Line 1 ", ProductionLineStatus.AT_RISK, 110)
        );
        assertThat(updated.name()).isEqualTo("CNC Line 1");
        assertThat(updated.status()).isEqualTo(ProductionLineStatus.AT_RISK);
        assertThat(updated.targetOutputPerHour()).isEqualTo(110);
    }
}
