package com.plantguard.production.repository;

import com.plantguard.production.entity.ProductionLine;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link ProductionLine} entities.
 */
public interface ProductionLineRepository extends JpaRepository<ProductionLine, UUID> {

    List<ProductionLine> findByPlantId(UUID plantId);

    Optional<ProductionLine> findByPlantIdAndCode(UUID plantId, String code);

    boolean existsByPlantIdAndCode(UUID plantId, String code);
}
