package com.plantguard.incident.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.incident.dto.IncidentApprovalRequest;
import com.plantguard.incident.dto.ResolveIncidentRequest;
import com.plantguard.incident.dto.TriageIncidentRequest;
import com.plantguard.incident.entity.Incident;
import com.plantguard.incident.entity.IncidentStatus;
import com.plantguard.incident.repository.IncidentHistoryRepository;
import com.plantguard.incident.repository.IncidentRepository;
import com.plantguard.incident.repository.MitigationActionRepository;
import com.plantguard.incident.repository.RiskAlertRepository;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.risk.entity.RiskSeverity;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {

    @Mock private IncidentRepository incidentRepository;
    @Mock private MitigationActionRepository mitigationActionRepository;
    @Mock private IncidentHistoryRepository incidentHistoryRepository;
    @Mock private RiskAlertRepository riskAlertRepository;
    @Mock private ProductionLineRepository productionLineRepository;
    @Mock private MachineRepository machineRepository;
    @Mock private PlantRepository plantRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private IncidentService incidentService;

    @Test
    void enforcesValidLifecycleTransitions() {
        UUID incidentId = UUID.randomUUID();
        Plant plant = new Plant("PLT-1", "Plant", "Pune", "UTC");
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line", ProductionLineStatus.AT_RISK, 100);
        Incident incident = new Incident(plant, line, null, null, "Vibration Alert", "High vibration", RiskSeverity.HIGH);
        ReflectionTestUtils.setField(incident, "id", incidentId);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));

        // Cannot approve while DETECTED
        assertThatThrownBy(() ->
            incidentService.decideApproval(incidentId, new IncidentApprovalRequest(true, null, "Manager", "ok"))
        ).isInstanceOf(InvalidRequestException.class);

        // Cannot resolve while DETECTED
        assertThatThrownBy(() ->
            incidentService.resolveIncident(incidentId, new ResolveIncidentRequest("Lead", "Fixed"))
        ).isInstanceOf(InvalidRequestException.class);

        // Triage works
        when(incidentRepository.save(incident)).thenReturn(incident);
        incidentService.triageIncident(incidentId, new TriageIncidentRequest("Tech-1", "Checking bearing", null, "Sup"));
        assertThat(incident.getStatus()).isEqualTo(IncidentStatus.TRIAGED);

        // Rejection keeps status TRIAGED
        incidentService.decideApproval(incidentId, new IncidentApprovalRequest(false, null, "Manager", "Need details"));
        assertThat(incident.getStatus()).isEqualTo(IncidentStatus.TRIAGED);

        // Cannot re-triage once TRIAGED
        assertThatThrownBy(() ->
            incidentService.triageIncident(incidentId, new TriageIncidentRequest("Tech-2", "Again", null, "Sup"))
        ).isInstanceOf(InvalidRequestException.class);
    }
}
