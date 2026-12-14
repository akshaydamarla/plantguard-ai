package com.plantguard.operations.shift.repository;

import com.plantguard.operations.shift.entity.Shift;
import com.plantguard.operations.shift.entity.ShiftStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link Shift} entities.
 */
public interface ShiftRepository extends JpaRepository<Shift, UUID> {

    boolean existsByPlantIdAndShiftCodeAndStartsAt(UUID plantId, String shiftCode, Instant startsAt);

    List<Shift> findByPlantIdOrderByStartsAtDesc(UUID plantId);

    List<Shift> findByPlantIdAndStatusOrderByStartsAtDesc(UUID plantId, ShiftStatus status);
}
