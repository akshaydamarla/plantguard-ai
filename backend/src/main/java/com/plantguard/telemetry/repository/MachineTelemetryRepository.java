package com.plantguard.telemetry.repository;

import com.plantguard.telemetry.entity.MachineTelemetry;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link MachineTelemetry} time-series readings.
 */
public interface MachineTelemetryRepository extends JpaRepository<MachineTelemetry, UUID> {

    boolean existsByMachineIdAndRecordedAt(UUID machineId, Instant recordedAt);

    Optional<MachineTelemetry> findFirstByMachineIdOrderByRecordedAtDesc(UUID machineId);

    List<MachineTelemetry> findByMachineIdOrderByRecordedAtDesc(UUID machineId, Pageable pageable);

    List<MachineTelemetry> findByMachineIdAndRecordedAtBetweenOrderByRecordedAtAsc(
        UUID machineId,
        Instant from,
        Instant to
    );
}
