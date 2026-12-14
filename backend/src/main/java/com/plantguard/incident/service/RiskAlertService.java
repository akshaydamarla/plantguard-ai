package com.plantguard.incident.service;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.incident.dto.RiskAlertResponse;
import com.plantguard.incident.entity.AlertStatus;
import com.plantguard.incident.entity.RiskAlert;
import com.plantguard.incident.repository.RiskAlertRepository;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.realtime.PlantEventType;
import com.plantguard.realtime.PlantRealtimeEvent;
import com.plantguard.risk.entity.RiskAssessment;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.risk.repository.RiskAssessmentRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for creating, prioritizing, and updating risk alerts.
 */
@Service
@Transactional(readOnly = true)
public class RiskAlertService {

    private final RiskAlertRepository riskAlertRepository;
    private final RiskAssessmentRepository riskAssessmentRepository;
    private final PlantRepository plantRepository;
    private final ApplicationEventPublisher eventPublisher;

    public RiskAlertService(
        RiskAlertRepository riskAlertRepository,
        RiskAssessmentRepository riskAssessmentRepository,
        PlantRepository plantRepository,
        ApplicationEventPublisher eventPublisher
    ) {
        this.riskAlertRepository = riskAlertRepository;
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.plantRepository = plantRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public RiskAlertResponse createFromAssessment(UUID riskAssessmentId) {
        RiskAssessment assessment = riskAssessmentRepository.findById(riskAssessmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Risk assessment not found with id: " + riskAssessmentId));

        if (assessment.getSeverity() == RiskSeverity.LOW) {
            throw new InvalidRequestException("Cannot generate disruption alert for LOW severity assessment");
        }

        BigDecimal priorityScore = BigDecimal.valueOf(assessment.getRiskScore())
            .setScale(2, RoundingMode.HALF_UP);
        String headline = assessment.getSeverity() + " " + assessment.getPrimaryRiskType()
            + " on line " + assessment.getProductionLine().getCode()
            + " (score " + assessment.getRiskScore() + ")";

        RiskAlert alert = new RiskAlert(
            assessment.getPlant(),
            assessment.getProductionLine(),
            assessment.getMachine(),
            assessment,
            assessment.getPrimaryRiskType(),
            assessment.getSeverity(),
            priorityScore,
            headline
        );
        RiskAlert saved = riskAlertRepository.save(alert);
        eventPublisher.publishEvent(PlantRealtimeEvent.of(
            PlantEventType.ALERT_CREATED,
            saved.getPlant().getId(),
            saved.getId(),
            saved.getSeverity().name(),
            saved.getHeadline(),
            Map.of("status", saved.getStatus().name(), "riskType", saved.getRiskType().name())
        ));
        return RiskAlertResponse.from(saved);
    }

    public List<RiskAlertResponse> getAlerts(UUID plantId, AlertStatus status) {
        List<RiskAlert> alerts;
        if (plantId != null && status != null) {
            ensurePlantExists(plantId);
            alerts = riskAlertRepository.findByPlantIdAndStatusOrderByPriorityScoreDescCreatedAtDesc(plantId, status);
        } else if (plantId != null) {
            ensurePlantExists(plantId);
            alerts = riskAlertRepository.findByPlantIdOrderByPriorityScoreDescCreatedAtDesc(plantId);
        } else {
            alerts = riskAlertRepository.findAll();
        }
        return alerts.stream().map(RiskAlertResponse::from).toList();
    }

    public RiskAlertResponse getAlertById(UUID id) {
        return RiskAlertResponse.from(findAlert(id));
    }

    @Transactional
    public RiskAlertResponse updateAlertStatus(UUID id, AlertStatus newStatus) {
        RiskAlert alert = findAlert(id);
        if (alert.getStatus() == AlertStatus.MITIGATED && newStatus != AlertStatus.MITIGATED) {
            throw new InvalidRequestException("Cannot reopen a MITIGATED alert");
        }
        alert.setStatus(newStatus);
        RiskAlert saved = riskAlertRepository.save(alert);
        eventPublisher.publishEvent(PlantRealtimeEvent.of(
            PlantEventType.ALERT_CREATED,
            saved.getPlant().getId(),
            saved.getId(),
            saved.getSeverity().name(),
            saved.getHeadline(),
            Map.of("status", saved.getStatus().name(), "riskType", saved.getRiskType().name())
        ));
        return RiskAlertResponse.from(saved);
    }

    private RiskAlert findAlert(UUID id) {
        return riskAlertRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Risk alert not found with id: " + id));
    }

    private void ensurePlantExists(UUID plantId) {
        if (!plantRepository.existsById(plantId)) {
            throw new ResourceNotFoundException("Plant not found with id: " + plantId);
        }
    }
}
