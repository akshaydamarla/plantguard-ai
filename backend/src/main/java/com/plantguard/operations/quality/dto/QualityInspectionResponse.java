package com.plantguard.operations.quality.dto;

import com.plantguard.operations.quality.entity.InspectionResult;
import com.plantguard.operations.quality.entity.QualityInspection;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * API representation of a {@link QualityInspection}.
 */
public record QualityInspectionResponse(
    UUID id,
    UUID productionOrderId,
    UUID productionLineId,
    String productionLineCode,
    UUID machineId,
    Instant inspectedAt,
    String characteristicName,
    BigDecimal measuredValue,
    String unitOfMeasure,
    BigDecimal lowerSpecLimit,
    BigDecimal upperSpecLimit,
    Integer sampleSize,
    Integer defectiveUnits,
    InspectionResult inspectionResult,
    String notes,
    Instant createdAt
) {

    public static QualityInspectionResponse from(QualityInspection inspection) {
        return new QualityInspectionResponse(
            inspection.getId(),
            inspection.getProductionOrder() == null ? null : inspection.getProductionOrder().getId(),
            inspection.getProductionLine().getId(),
            inspection.getProductionLine().getCode(),
            inspection.getMachine() == null ? null : inspection.getMachine().getId(),
            inspection.getInspectedAt(),
            inspection.getCharacteristicName(),
            inspection.getMeasuredValue(),
            inspection.getUnitOfMeasure(),
            inspection.getLowerSpecLimit(),
            inspection.getUpperSpecLimit(),
            inspection.getSampleSize(),
            inspection.getDefectiveUnits(),
            inspection.getInspectionResult(),
            inspection.getNotes(),
            inspection.getCreatedAt()
        );
    }
}
