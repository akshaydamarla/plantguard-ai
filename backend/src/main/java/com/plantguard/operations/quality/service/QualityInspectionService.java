package com.plantguard.operations.quality.service;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.operations.quality.dto.CreateQualityInspectionRequest;
import com.plantguard.operations.quality.dto.QualityInspectionResponse;
import com.plantguard.operations.quality.entity.QualityInspection;
import com.plantguard.operations.quality.repository.QualityInspectionRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.production.repository.ProductionOrderRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for recording and querying quality control inspections.
 */
@Service
@Transactional(readOnly = true)
public class QualityInspectionService {

    private final QualityInspectionRepository qualityInspectionRepository;
    private final ProductionLineRepository productionLineRepository;
    private final ProductionOrderRepository productionOrderRepository;
    private final MachineRepository machineRepository;

    public QualityInspectionService(
        QualityInspectionRepository qualityInspectionRepository,
        ProductionLineRepository productionLineRepository,
        ProductionOrderRepository productionOrderRepository,
        MachineRepository machineRepository
    ) {
        this.qualityInspectionRepository = qualityInspectionRepository;
        this.productionLineRepository = productionLineRepository;
        this.productionOrderRepository = productionOrderRepository;
        this.machineRepository = machineRepository;
    }

    @Transactional
    public QualityInspectionResponse createInspection(CreateQualityInspectionRequest request) {
        int defective = request.defectiveUnits() == null ? 0 : request.defectiveUnits();
        if (defective > request.sampleSize()) {
            throw new InvalidRequestException("defectiveUnits cannot exceed sampleSize");
        }
        if (request.lowerSpecLimit() != null
            && request.upperSpecLimit() != null
            && request.lowerSpecLimit().compareTo(request.upperSpecLimit()) > 0) {
            throw new InvalidRequestException("lowerSpecLimit cannot exceed upperSpecLimit");
        }

        ProductionLine line = productionLineRepository.findById(request.productionLineId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Production line not found with id: " + request.productionLineId()
            ));

        ProductionOrder order = null;
        if (request.productionOrderId() != null) {
            order = productionOrderRepository.findById(request.productionOrderId())
                .orElseThrow(() -> new ResourceNotFoundException(
                    "Production order not found with id: " + request.productionOrderId()
                ));
            if (!order.getProductionLine().getId().equals(line.getId())) {
                throw new InvalidRequestException("Production order does not belong to the specified production line");
            }
        }

        Machine machine = null;
        if (request.machineId() != null) {
            machine = machineRepository.findById(request.machineId())
                .orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + request.machineId()));
            if (!machine.getProductionLine().getId().equals(line.getId())) {
                throw new InvalidRequestException("Machine does not belong to the specified production line");
            }
        }

        QualityInspection inspection = new QualityInspection(
            order,
            line,
            machine,
            request.inspectedAt() != null ? request.inspectedAt() : Instant.now(),
            request.characteristicName().trim(),
            request.measuredValue().setScale(4, RoundingMode.HALF_UP),
            request.unitOfMeasure() == null ? null : request.unitOfMeasure().trim(),
            scaleLimit(request.lowerSpecLimit()),
            scaleLimit(request.upperSpecLimit()),
            request.sampleSize(),
            defective,
            request.inspectionResult(),
            request.notes() == null ? null : request.notes().trim()
        );
        return QualityInspectionResponse.from(qualityInspectionRepository.save(inspection));
    }

    public List<QualityInspectionResponse> getInspections(
        UUID productionLineId,
        UUID machineId,
        UUID productionOrderId
    ) {
        List<QualityInspection> results;
        if (productionOrderId != null) {
            if (!productionOrderRepository.existsById(productionOrderId)) {
                throw new ResourceNotFoundException("Production order not found with id: " + productionOrderId);
            }
            results = qualityInspectionRepository.findByProductionOrderIdOrderByInspectedAtDesc(productionOrderId);
        } else if (machineId != null) {
            if (!machineRepository.existsById(machineId)) {
                throw new ResourceNotFoundException("Machine not found with id: " + machineId);
            }
            results = qualityInspectionRepository.findByMachineIdOrderByInspectedAtDesc(machineId);
        } else if (productionLineId != null) {
            if (!productionLineRepository.existsById(productionLineId)) {
                throw new ResourceNotFoundException("Production line not found with id: " + productionLineId);
            }
            results = qualityInspectionRepository.findByProductionLineIdOrderByInspectedAtDesc(productionLineId);
        } else {
            results = qualityInspectionRepository.findAll();
        }
        return results.stream().map(QualityInspectionResponse::from).toList();
    }

    public QualityInspectionResponse getInspectionById(UUID id) {
        QualityInspection inspection = qualityInspectionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Quality inspection not found with id: " + id));
        return QualityInspectionResponse.from(inspection);
    }

    private BigDecimal scaleLimit(BigDecimal limit) {
        return limit == null ? null : limit.setScale(4, RoundingMode.HALF_UP);
    }
}
