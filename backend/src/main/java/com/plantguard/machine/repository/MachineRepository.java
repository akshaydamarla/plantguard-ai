package com.plantguard.machine.repository;

import com.plantguard.machine.entity.Machine;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link Machine} entities.
 */
public interface MachineRepository extends JpaRepository<Machine, UUID> {

    List<Machine> findByProductionLineId(UUID productionLineId);

    Optional<Machine> findByProductionLineIdAndCode(UUID productionLineId, String code);

    boolean existsByProductionLineIdAndCode(UUID productionLineId, String code);
}
