package com.plantguard.operations.shift.repository;

import com.plantguard.operations.shift.entity.ShiftNote;
import com.plantguard.operations.shift.entity.ShiftNoteProcessingStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link ShiftNote} entities.
 */
public interface ShiftNoteRepository extends JpaRepository<ShiftNote, UUID> {

    List<ShiftNote> findByShiftIdOrderByNotedAtDesc(UUID shiftId);

    List<ShiftNote> findByProductionLineIdOrderByNotedAtDesc(UUID productionLineId);

    List<ShiftNote> findByProcessingStatusOrderByNotedAtDesc(ShiftNoteProcessingStatus processingStatus);
}
