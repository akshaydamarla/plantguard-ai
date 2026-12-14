package com.plantguard.operations.quality.repository;

import com.plantguard.operations.quality.entity.QualityInspection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link QualityInspection} entities.
 */
public interface QualityInspectionRepository extends JpaRepository<QualityInspection, UUID> {

    List<QualityInspection> findByProductionLineIdOrderByInspectedAtDesc(UUID productionLineId);

    List<QualityInspection> findByMachineIdOrderByInspectedAtDesc(UUID machineId);

    List<QualityInspection> findByProductionOrderIdOrderByInspectedAtDesc(UUID productionOrderId);
}
