package com.plantguard.production.service;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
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
import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.entity.ProductionOrderMaterial;
import com.plantguard.production.entity.ProductionOrderStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.production.repository.ProductionOrderMaterialRepository;
import com.plantguard.production.repository.ProductionOrderRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for production orders and material allocations.
 */
@Service
@Transactional(readOnly = true)
public class ProductionOrderService {

    private final ProductionOrderRepository productionOrderRepository;
    private final ProductionOrderMaterialRepository productionOrderMaterialRepository;
    private final PlantRepository plantRepository;
    private final ProductionLineRepository productionLineRepository;
    private final InventoryItemRepository inventoryItemRepository;

    public ProductionOrderService(
        ProductionOrderRepository productionOrderRepository,
        ProductionOrderMaterialRepository productionOrderMaterialRepository,
        PlantRepository plantRepository,
        ProductionLineRepository productionLineRepository,
        InventoryItemRepository inventoryItemRepository
    ) {
        this.productionOrderRepository = productionOrderRepository;
        this.productionOrderMaterialRepository = productionOrderMaterialRepository;
        this.plantRepository = plantRepository;
        this.productionLineRepository = productionLineRepository;
        this.inventoryItemRepository = inventoryItemRepository;
    }

    @Transactional
    public ProductionOrderResponse createOrder(CreateProductionOrderRequest request) {
        Plant plant = plantRepository.findById(request.plantId())
            .orElseThrow(() -> new ResourceNotFoundException("Plant not found with id: " + request.plantId()));
        ProductionLine line = productionLineRepository.findById(request.productionLineId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Production line not found with id: " + request.productionLineId()
            ));

        if (!line.getPlant().getId().equals(plant.getId())) {
            throw new InvalidRequestException("Production line does not belong to the specified plant");
        }

        String orderNumber = request.orderNumber().trim();
        if (productionOrderRepository.existsByPlantIdAndOrderNumber(plant.getId(), orderNumber)) {
            throw new DuplicateResourceException(
                "Production order already exists with number '" + orderNumber + "' in plant " + plant.getId()
            );
        }

        BigDecimal orderValue = request.orderValueAmount() == null
            ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            : request.orderValueAmount().setScale(2, RoundingMode.HALF_UP);
        String currency = (request.currencyCode() == null || request.currencyCode().isBlank())
            ? "INR"
            : request.currencyCode().trim().toUpperCase(Locale.ROOT);

        ProductionOrder order = new ProductionOrder(
            plant,
            line,
            orderNumber,
            request.productCode().trim(),
            request.productName() == null ? null : request.productName().trim(),
            request.plannedQuantity(),
            request.priority(),
            request.dueAt(),
            orderValue,
            currency
        );
        return ProductionOrderResponse.from(productionOrderRepository.save(order));
    }

    public List<ProductionOrderResponse> getOrders(UUID plantId, UUID productionLineId) {
        List<ProductionOrder> orders;
        if (productionLineId != null) {
            if (!productionLineRepository.existsById(productionLineId)) {
                throw new ResourceNotFoundException("Production line not found with id: " + productionLineId);
            }
            orders = productionOrderRepository.findByProductionLineIdOrderByDueAtAsc(productionLineId);
        } else if (plantId != null) {
            if (!plantRepository.existsById(plantId)) {
                throw new ResourceNotFoundException("Plant not found with id: " + plantId);
            }
            orders = productionOrderRepository.findByPlantIdOrderByDueAtAsc(plantId);
        } else {
            orders = productionOrderRepository.findAll();
        }
        return orders.stream().map(ProductionOrderResponse::from).toList();
    }

    public ProductionOrderResponse getOrderById(UUID id) {
        return ProductionOrderResponse.from(findOrder(id));
    }

    @Transactional
    public ProductionOrderResponse updateOrder(UUID id, UpdateProductionOrderRequest request) {
        ProductionOrder order = findOrder(id);
        if (request.completedQuantity() > order.getPlannedQuantity()) {
            throw new InvalidRequestException("completedQuantity cannot exceed plannedQuantity");
        }

        order.setCompletedQuantity(request.completedQuantity());
        order.setStatus(request.status());
        if (request.dueAt() != null) {
            order.setDueAt(request.dueAt());
        }
        if (request.status() == ProductionOrderStatus.IN_PROGRESS && order.getStartedAt() == null) {
            order.setStartedAt(Instant.now());
        }
        if (request.status() == ProductionOrderStatus.COMPLETED) {
            if (order.getCompletedAt() == null) {
                order.setCompletedAt(Instant.now());
            }
        } else {
            order.setCompletedAt(null);
        }

        return ProductionOrderResponse.from(productionOrderRepository.save(order));
    }

    @Transactional
    public ProductionOrderMaterialResponse addOrderMaterial(UUID orderId, AllocateOrderMaterialRequest request) {
        ProductionOrder order = findOrder(orderId);
        InventoryItem item = inventoryItemRepository.findById(request.inventoryItemId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Inventory item not found with id: " + request.inventoryItemId()
            ));

        if (!item.getPlant().getId().equals(order.getPlant().getId())) {
            throw new InvalidRequestException("Inventory item does not belong to the production order's plant");
        }
        if (productionOrderMaterialRepository.existsByProductionOrderIdAndInventoryItemId(order.getId(), item.getId())) {
            throw new DuplicateResourceException("Material is already attached to production order " + order.getId());
        }

        BigDecimal required = request.requiredQuantity().setScale(3, RoundingMode.HALF_UP);
        BigDecimal allocated = request.allocatedQuantity() == null
            ? BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP)
            : request.allocatedQuantity().setScale(3, RoundingMode.HALF_UP);

        if (allocated.compareTo(required) > 0) {
            throw new InvalidRequestException("allocatedQuantity cannot exceed requiredQuantity");
        }
        BigDecimal updatedReserved = item.getReservedQuantity().add(allocated);
        if (updatedReserved.compareTo(item.getOnHandQuantity()) > 0) {
            throw new InvalidRequestException("Insufficient unreserved inventory on hand for allocation");
        }
        item.setReservedQuantity(updatedReserved);
        inventoryItemRepository.save(item);

        ProductionOrderMaterial material = new ProductionOrderMaterial(order, item, required, allocated);
        return ProductionOrderMaterialResponse.from(productionOrderMaterialRepository.save(material));
    }

    public List<ProductionOrderMaterialResponse> getOrderMaterials(UUID orderId) {
        findOrder(orderId);
        return productionOrderMaterialRepository.findByProductionOrderId(orderId).stream()
            .map(ProductionOrderMaterialResponse::from)
            .toList();
    }

    private ProductionOrder findOrder(UUID id) {
        return productionOrderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Production order not found with id: " + id));
    }
}
