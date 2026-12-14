package com.plantguard.production.repository;

import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.entity.ProductionOrderStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link ProductionOrder} entities.
 */
public interface ProductionOrderRepository extends JpaRepository<ProductionOrder, UUID> {

    boolean existsByPlantIdAndOrderNumber(UUID plantId, String orderNumber);

    List<ProductionOrder> findByPlantIdOrderByDueAtAsc(UUID plantId);

    List<ProductionOrder> findByProductionLineIdOrderByDueAtAsc(UUID productionLineId);

    List<ProductionOrder> findByProductionLineIdAndStatusInOrderByDueAtAsc(
        UUID productionLineId,
        List<ProductionOrderStatus> statuses
    );
}
