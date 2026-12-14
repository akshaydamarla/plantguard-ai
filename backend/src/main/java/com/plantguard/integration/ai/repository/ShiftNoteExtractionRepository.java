package com.plantguard.integration.ai.repository;

import com.plantguard.integration.ai.entity.ShiftNoteExtraction;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftNoteExtractionRepository extends JpaRepository<ShiftNoteExtraction, UUID> {

    Optional<ShiftNoteExtraction> findByShiftNoteId(UUID shiftNoteId);
}
