package com.plantguard.incident.repository;

import com.plantguard.incident.entity.AlertStatus;
import com.plantguard.incident.entity.RiskAlert;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RiskAlertRepository extends JpaRepository<RiskAlert, UUID> {

    List<RiskAlert> findByPlantIdOrderByPriorityScoreDescCreatedAtDesc(UUID plantId);

    List<RiskAlert> findByPlantIdAndStatusOrderByPriorityScoreDescCreatedAtDesc(UUID plantId, AlertStatus status);
}
