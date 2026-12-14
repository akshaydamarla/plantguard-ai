package com.plantguard.operations.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.operations.inventory.dto.CreateInventoryItemRequest;
import com.plantguard.operations.inventory.dto.InventoryItemResponse;
import com.plantguard.operations.inventory.entity.InventoryItem;
import com.plantguard.operations.inventory.repository.InventoryItemRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryItemRepository inventoryItemRepository;
    @Mock
    private PlantRepository plantRepository;

    @InjectMocks
    private InventoryService inventoryService;

    @Test
    void createInventoryItemRejectsReservedGreaterThanOnHand() {
        UUID plantId = UUID.randomUUID();
        Plant plant = new Plant("PLT-1", "Plant 1", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", plantId);

        when(plantRepository.findById(plantId)).thenReturn(Optional.of(plant));
        when(inventoryItemRepository.existsByPlantIdAndMaterialCode(plantId, "MAT-1")).thenReturn(false);

        assertThatThrownBy(() ->
            inventoryService.createInventoryItem(new CreateInventoryItemRequest(
                plantId, "MAT-1", "Aluminum", "KG",
                new BigDecimal("10.000"), new BigDecimal("20.000"), new BigDecimal("5.000"), null, null
            ))
        ).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void createInventoryItemComputesAvailableQuantity() {
        UUID plantId = UUID.randomUUID();
        Plant plant = new Plant("PLT-1", "Plant 1", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", plantId);

        when(plantRepository.findById(plantId)).thenReturn(Optional.of(plant));
        when(inventoryItemRepository.existsByPlantIdAndMaterialCode(plantId, "MAT-1")).thenReturn(false);
        when(inventoryItemRepository.save(any(InventoryItem.class))).thenAnswer(inv -> {
            InventoryItem saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        InventoryItemResponse response = inventoryService.createInventoryItem(new CreateInventoryItemRequest(
            plantId, "MAT-1", "Aluminum", "KG",
            new BigDecimal("100.000"), new BigDecimal("25.000"), new BigDecimal("20.000"), "Hindalco", null
        ));

        assertThat(response.availableQuantity()).isEqualByComparingTo("75.000");
    }
}
