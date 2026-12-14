package com.plantguard.risk.dto;

import com.plantguard.risk.entity.RiskAssessment;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.risk.entity.RiskType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Public API response for a persisted {@link RiskAssessment}.
 */
public record RiskAssessmentResponse(
    UUID id,
    UUID plantId,
    UUID productionLineId,
    String productionLineCode,
    UUID machineId,
    String machineCode,
    Short riskScore,
    RiskSeverity severity,
    RiskType primaryRiskType,
    BigDecimal revenueAtRisk,
    String explanation,
    Instant assessedAt,
    List<RiskFactorResponse> factors
) {

    public static RiskAssessmentResponse from(RiskAssessment assessment) {
        return new RiskAssessmentResponse(
            assessment.getId(),
            assessment.getPlant().getId(),
            assessment.getProductionLine().getId(),
            assessment.getProductionLine().getCode(),
            assessment.getMachine() == null ? null : assessment.getMachine().getId(),
            assessment.getMachine() == null ? null : assessment.getMachine().getCode(),
            assessment.getRiskScore(),
            assessment.getSeverity(),
            assessment.getPrimaryRiskType(),
            assessment.getRevenueAtRisk(),
            assessment.getExplanation(),
            assessment.getAssessedAt(),
            assessment.getFactors().stream().map(RiskFactorResponse::from).toList()
        );
    }
}
