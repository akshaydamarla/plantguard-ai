package com.plantguard.operations.inventory.repository;

import com.plantguard.operations.inventory.entity.InventoryItem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link InventoryItem} entities.
 */
public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {

    boolean existsByPlantIdAndMaterialCode(UUID plantId, String materialCode);

    Optional<InventoryItem> findByPlantIdAndMaterialCode(UUID plantId, String materialCode);

    List<InventoryItem> findByPlantIdOrderByMaterialCodeAsc(UUID plantId);
}
