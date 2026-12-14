package com.plantguard.production.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.operations.inventory.entity.InventoryItem;
import com.plantguard.operations.inventory.repository.InventoryItemRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.dto.AllocateOrderMaterialRequest;
import com.plantguard.production.dto.CreateProductionOrderRequest;
import com.plantguard.production.dto.ProductionOrderMaterialResponse;
import com.plantguard.production.dto.ProductionOrderResponse;
import com.plantguard.production.dto.UpdateProductionOrderRequest;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.entity.ProductionOrderMaterial;
import com.plantguard.production.entity.ProductionOrderStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.production.repository.ProductionOrderMaterialRepository;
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
class ProductionOrderServiceTest {

    @Mock
    private ProductionOrderRepository productionOrderRepository;
    @Mock
    private ProductionOrderMaterialRepository productionOrderMaterialRepository;
    @Mock
    private PlantRepository plantRepository;
    @Mock
    private ProductionLineRepository productionLineRepository;
    @Mock
    private InventoryItemRepository inventoryItemRepository;

    @InjectMocks
    private ProductionOrderService productionOrderService;

    @Test
    void createOrderRejectsLineFromDifferentPlant() {
        UUID plant1Id = UUID.randomUUID();
        UUID plant2Id = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();

        Plant plant1 = new Plant("PLT-1", "Plant 1", "Pune", "UTC");
        ReflectionTestUtils.setField(plant1, "id", plant1Id);
        Plant plant2 = new Plant("PLT-2", "Plant 2", "Pune", "UTC");
        ReflectionTestUtils.setField(plant2, "id", plant2Id);
        ProductionLine line = new ProductionLine(plant2, "LINE-1", "Line 1", ProductionLineStatus.RUNNING, 100);
        ReflectionTestUtils.setField(line, "id", lineId);

        when(plantRepository.findById(plant1Id)).thenReturn(Optional.of(plant1));
        when(productionLineRepository.findById(lineId)).thenReturn(Optional.of(line));

        assertThatThrownBy(() ->
            productionOrderService.createOrder(new CreateProductionOrderRequest(
                plant1Id, lineId, "ORD-401", "P-100", "Gear", 500, (short) 2, Instant.now().plusSeconds(3600),
                new BigDecimal("18500.00"), "USD"
            ))
        ).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void updateOrderSetsCompletedAtAndRejectsOverCompletion() {
        UUID plantId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        Plant plant = new Plant("PLT-1", "Plant 1", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", plantId);
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line 1", ProductionLineStatus.RUNNING, 100);
        ReflectionTestUtils.setField(line, "id", lineId);
        ProductionOrder order = new ProductionOrder(
            plant, line, "ORD-401", "P-100", "Gear", 100, (short) 2, Instant.now().plusSeconds(3600),
            new BigDecimal("18500.00"), "USD"
        );
        ReflectionTestUtils.setField(order, "id", orderId);

        when(productionOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(productionOrderRepository.save(order)).thenReturn(order);

        assertThatThrownBy(() ->
            productionOrderService.updateOrder(orderId, new UpdateProductionOrderRequest(150, ProductionOrderStatus.IN_PROGRESS, null))
        ).isInstanceOf(InvalidRequestException.class);

        ProductionOrderResponse completed = productionOrderService.updateOrder(
            orderId,
            new UpdateProductionOrderRequest(100, ProductionOrderStatus.COMPLETED, null)
        );
        assertThat(completed.status()).isEqualTo(ProductionOrderStatus.COMPLETED);
        assertThat(completed.completedAt()).isNotNull();
    }

    @Test
    void addOrderMaterialReservesInventoryAndRejectsInsufficientStock() {
        UUID plantId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();

        Plant plant = new Plant("PLT-1", "Plant 1", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", plantId);
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line 1", ProductionLineStatus.RUNNING, 100);
        ReflectionTestUtils.setField(line, "id", lineId);
        ProductionOrder order = new ProductionOrder(
            plant, line, "ORD-401", "P-100", "Gear", 100, (short) 2, Instant.now().plusSeconds(3600),
            new BigDecimal("18500.00"), "USD"
        );
        ReflectionTestUtils.setField(order, "id", orderId);

        InventoryItem item = new InventoryItem(
            plant, "MAT-STEEL", "Steel Rod", "KG",
            new BigDecimal("50.000"), new BigDecimal("10.000"), new BigDecimal("15.000"), "Tata", null
        );
        ReflectionTestUtils.setField(item, "id", itemId);

        when(productionOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(inventoryItemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(productionOrderMaterialRepository.existsByProductionOrderIdAndInventoryItemId(orderId, itemId)).thenReturn(false);
        when(inventoryItemRepository.save(item)).thenReturn(item);
        when(productionOrderMaterialRepository.save(any(ProductionOrderMaterial.class))).thenAnswer(inv -> {
            ProductionOrderMaterial saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        assertThatThrownBy(() ->
            productionOrderService.addOrderMaterial(orderId, new AllocateOrderMaterialRequest(
                itemId, new BigDecimal("45.000"), new BigDecimal("45.000")
            ))
        ).isInstanceOf(InvalidRequestException.class);

        ProductionOrderMaterialResponse allocated = productionOrderService.addOrderMaterial(
            orderId,
            new AllocateOrderMaterialRequest(itemId, new BigDecimal("30.000"), new BigDecimal("25.000"))
        );
        assertThat(allocated.allocatedQuantity()).isEqualByComparingTo("25.000");
        assertThat(item.getReservedQuantity()).isEqualByComparingTo("35.000");
    }
}
