package com.plantguard.incident.repository;

import com.plantguard.incident.entity.IncidentHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentHistoryRepository extends JpaRepository<IncidentHistory, UUID> {

    List<IncidentHistory> findByIncidentIdOrderByOccurredAtAsc(UUID incidentId);
}
