package com.plantguard.incident.repository;

import com.plantguard.incident.entity.Incident;
import com.plantguard.incident.entity.IncidentStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentRepository extends JpaRepository<Incident, UUID> {

    List<Incident> findByPlantIdOrderByCreatedAtDesc(UUID plantId);

    List<Incident> findByPlantIdAndStatusOrderByCreatedAtDesc(UUID plantId, IncidentStatus status);
}
