package com.plantguard.incident.dto;

import com.plantguard.incident.entity.Incident;
import com.plantguard.incident.entity.IncidentStatus;
import com.plantguard.risk.entity.RiskSeverity;
import java.time.Instant;
import java.util.UUID;

public record IncidentResponse(
    UUID id,
    UUID plantId,
    UUID productionLineId,
    UUID machineId,
    UUID riskAlertId,
    String title,
    String description,
    RiskSeverity severity,
    IncidentStatus status,
    String assignedTo,
    String investigationNotes,
    String approvedBy,
    Instant approvedAt,
    String resolutionNotes,
    String resolvedBy,
    Instant resolvedAt,
    Instant createdAt,
    Instant updatedAt
) {

    public static IncidentResponse from(Incident incident) {
        return new IncidentResponse(
            incident.getId(),
            incident.getPlant().getId(),
            incident.getProductionLine().getId(),
            incident.getMachine() == null ? null : incident.getMachine().getId(),
            incident.getRiskAlert() == null ? null : incident.getRiskAlert().getId(),
            incident.getTitle(),
            incident.getDescription(),
            incident.getSeverity(),
            incident.getStatus(),
            incident.getAssignedTo(),
            incident.getInvestigationNotes(),
            incident.getApprovedBy(),
            incident.getApprovedAt(),
            incident.getResolutionNotes(),
            incident.getResolvedBy(),
            incident.getResolvedAt(),
            incident.getCreatedAt(),
            incident.getUpdatedAt()
        );
    }
}
