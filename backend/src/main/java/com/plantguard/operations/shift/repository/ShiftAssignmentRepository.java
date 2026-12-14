package com.plantguard.operations.shift.repository;

import com.plantguard.operations.shift.entity.ShiftAssignment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link ShiftAssignment} entities.
 */
public interface ShiftAssignmentRepository extends JpaRepository<ShiftAssignment, UUID> {

    boolean existsByShiftIdAndOperatorCode(UUID shiftId, String operatorCode);

    List<ShiftAssignment> findByShiftId(UUID shiftId);

    List<ShiftAssignment> findByProductionLineId(UUID productionLineId);
}
