package com.plantguard.risk.repository;

import com.plantguard.risk.entity.RiskAssessment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link RiskAssessment} entities.
 */
public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, UUID> {

    Optional<RiskAssessment> findFirstByMachineIdOrderByAssessedAtDesc(UUID machineId);

    Optional<RiskAssessment> findFirstByProductionLineIdOrderByAssessedAtDesc(UUID productionLineId);

    List<RiskAssessment> findByProductionLineIdOrderByAssessedAtDesc(UUID productionLineId);

    List<RiskAssessment> findByPlantIdOrderByAssessedAtDesc(UUID plantId);
}
