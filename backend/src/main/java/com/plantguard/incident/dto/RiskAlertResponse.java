package com.plantguard.incident.dto;

import com.plantguard.incident.entity.AlertStatus;
import com.plantguard.incident.entity.RiskAlert;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.risk.entity.RiskType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RiskAlertResponse(
    UUID id,
    UUID plantId,
    UUID productionLineId,
    UUID machineId,
    UUID riskAssessmentId,
    RiskType riskType,
    RiskSeverity severity,
    AlertStatus status,
    BigDecimal priorityScore,
    String headline,
    Instant createdAt,
    Instant updatedAt
) {

    public static RiskAlertResponse from(RiskAlert alert) {
        return new RiskAlertResponse(
            alert.getId(),
            alert.getPlant().getId(),
            alert.getProductionLine().getId(),
            alert.getMachine() == null ? null : alert.getMachine().getId(),
            alert.getRiskAssessment().getId(),
            alert.getRiskType(),
            alert.getSeverity(),
            alert.getStatus(),
            alert.getPriorityScore(),
            alert.getHeadline(),
            alert.getCreatedAt(),
            alert.getUpdatedAt()
        );
    }
}
