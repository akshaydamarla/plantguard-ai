package com.plantguard.integration.ai.repository;

import com.plantguard.integration.ai.entity.IncidentAiPlaybook;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentAiPlaybookRepository extends JpaRepository<IncidentAiPlaybook, UUID> {

    List<IncidentAiPlaybook> findByIncidentIdOrderByGeneratedAtDesc(UUID incidentId);
}
