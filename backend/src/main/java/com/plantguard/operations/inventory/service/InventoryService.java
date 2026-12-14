package com.plantguard.operations.inventory.service;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.operations.inventory.dto.CreateInventoryItemRequest;
import com.plantguard.operations.inventory.dto.InventoryItemResponse;
import com.plantguard.operations.inventory.dto.UpdateInventoryItemRequest;
import com.plantguard.operations.inventory.entity.InventoryItem;
import com.plantguard.operations.inventory.repository.InventoryItemRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for managing plant inventory items.
 */
@Service
@Transactional(readOnly = true)
public class InventoryService {

    private final InventoryItemRepository inventoryItemRepository;
    private final PlantRepository plantRepository;

    public InventoryService(InventoryItemRepository inventoryItemRepository, PlantRepository plantRepository) {
        this.inventoryItemRepository = inventoryItemRepository;
        this.plantRepository = plantRepository;
    }

    @Transactional
    public InventoryItemResponse createInventoryItem(CreateInventoryItemRequest request) {
        Plant plant = plantRepository.findById(request.plantId())
            .orElseThrow(() -> new ResourceNotFoundException("Plant not found with id: " + request.plantId()));

        String materialCode = request.materialCode().trim();
        if (inventoryItemRepository.existsByPlantIdAndMaterialCode(plant.getId(), materialCode)) {
            throw new DuplicateResourceException(
                "Inventory item already exists with code '" + materialCode + "' in plant " + plant.getId()
            );
        }

        BigDecimal onHand = scaleQty(request.onHandQuantity(), BigDecimal.ZERO);
        BigDecimal reserved = scaleQty(request.reservedQuantity(), BigDecimal.ZERO);
        BigDecimal reorder = scaleQty(request.reorderLevel(), BigDecimal.ZERO);

        if (reserved.compareTo(onHand) > 0) {
            throw new InvalidRequestException("reservedQuantity cannot exceed onHandQuantity");
        }

        InventoryItem item = new InventoryItem(
            plant,
            materialCode,
            request.materialName().trim(),
            request.unitOfMeasure().trim(),
            onHand,
            reserved,
            reorder,
            request.supplierName() == null ? null : request.supplierName().trim(),
            request.expectedRestockAt()
        );
        return InventoryItemResponse.from(inventoryItemRepository.save(item));
    }

    public List<InventoryItemResponse> getInventoryItems(UUID plantId) {
        List<InventoryItem> items;
        if (plantId != null) {
            if (!plantRepository.existsById(plantId)) {
                throw new ResourceNotFoundException("Plant not found with id: " + plantId);
            }
            items = inventoryItemRepository.findByPlantIdOrderByMaterialCodeAsc(plantId);
        } else {
            items = inventoryItemRepository.findAll();
        }
        return items.stream().map(InventoryItemResponse::from).toList();
    }

    public InventoryItemResponse getInventoryItemById(UUID id) {
        return InventoryItemResponse.from(findItem(id));
    }

    @Transactional
    public InventoryItemResponse updateInventoryItem(UUID id, UpdateInventoryItemRequest request) {
        InventoryItem item = findItem(id);
        BigDecimal onHand = scaleQty(request.onHandQuantity(), BigDecimal.ZERO);
        BigDecimal reserved = scaleQty(request.reservedQuantity(), BigDecimal.ZERO);
        BigDecimal reorder = scaleQty(request.reorderLevel(), BigDecimal.ZERO);

        if (reserved.compareTo(onHand) > 0) {
            throw new InvalidRequestException("reservedQuantity cannot exceed onHandQuantity");
        }

        item.setOnHandQuantity(onHand);
        item.setReservedQuantity(reserved);
        item.setReorderLevel(reorder);
        item.setSupplierName(request.supplierName() == null ? null : request.supplierName().trim());
        item.setExpectedRestockAt(request.expectedRestockAt());
        return InventoryItemResponse.from(inventoryItemRepository.save(item));
    }

    private InventoryItem findItem(UUID id) {
        return inventoryItemRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found with id: " + id));
    }

    private BigDecimal scaleQty(BigDecimal value, BigDecimal defaultVal) {
        BigDecimal resolved = value == null ? defaultVal : value;
        return resolved.setScale(3, RoundingMode.HALF_UP);
    }
}
