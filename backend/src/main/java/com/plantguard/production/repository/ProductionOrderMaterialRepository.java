package com.plantguard.production.repository;

import com.plantguard.production.entity.ProductionOrderMaterial;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link ProductionOrderMaterial} entities.
 */
public interface ProductionOrderMaterialRepository extends JpaRepository<ProductionOrderMaterial, UUID> {

    boolean existsByProductionOrderIdAndInventoryItemId(UUID productionOrderId, UUID inventoryItemId);

    List<ProductionOrderMaterial> findByProductionOrderId(UUID productionOrderId);

    List<ProductionOrderMaterial> findByInventoryItemId(UUID inventoryItemId);
}
