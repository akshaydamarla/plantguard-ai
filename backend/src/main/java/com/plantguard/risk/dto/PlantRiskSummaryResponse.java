package com.plantguard.risk.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Aggregated plant health and latest line risk summary.
 */
public record PlantRiskSummaryResponse(
    UUID plantId,
    String plantCode,
    int plantHealthScore,
    BigDecimal totalRevenueAtRisk,
    int highOrCriticalLinesCount,
    List<RiskAssessmentResponse> latestAssessments
) {
}
