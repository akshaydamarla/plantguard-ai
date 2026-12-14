package com.plantguard.incident.repository;

import com.plantguard.incident.entity.MitigationAction;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MitigationActionRepository extends JpaRepository<MitigationAction, UUID> {

    List<MitigationAction> findByIncidentIdOrderByCreatedAtAsc(UUID incidentId);
}
