package com.plantguard.risk.dto;

import com.plantguard.risk.entity.RiskFactor;
import java.util.UUID;

/**
 * Explainable factor contributing to a risk assessment score.
 */
public record RiskFactorResponse(
    UUID id,
    String category,
    Short points,
    String description,
    String metricValue
) {

    public static RiskFactorResponse from(RiskFactor factor) {
        return new RiskFactorResponse(
            factor.getId(),
            factor.getCategory(),
            factor.getPoints(),
            factor.getDescription(),
            factor.getMetricValue()
        );
    }
}
