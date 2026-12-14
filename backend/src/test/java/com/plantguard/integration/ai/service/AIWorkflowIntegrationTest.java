package com.plantguard.integration.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.AIServiceException;
import com.plantguard.incident.dto.CreateIncidentRequest;
import com.plantguard.incident.dto.IncidentResponse;
import com.plantguard.incident.dto.MitigationActionResponse;
import com.plantguard.incident.entity.ApprovalStatus;
import com.plantguard.incident.entity.MitigationSource;
import com.plantguard.incident.service.IncidentService;
import com.plantguard.integration.ai.AIServiceClient;
import com.plantguard.integration.ai.dto.FastApiExtractNotesResponse;
import com.plantguard.integration.ai.dto.FastApiPlaybookResponse;
import com.plantguard.integration.ai.dto.IncidentPlaybookResponse;
import com.plantguard.integration.ai.dto.ShiftNoteExtractionResponse;
import com.plantguard.machine.dto.CreateMachineRequest;
import com.plantguard.machine.dto.MachineResponse;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.service.MachineService;
import com.plantguard.operations.shift.dto.CreateShiftNoteRequest;
import com.plantguard.operations.shift.dto.CreateShiftRequest;
import com.plantguard.operations.shift.dto.ShiftNoteResponse;
import com.plantguard.operations.shift.dto.ShiftResponse;
import com.plantguard.operations.shift.entity.ShiftNoteProcessingStatus;
import com.plantguard.operations.shift.entity.ShiftNoteSourceType;
import com.plantguard.operations.shift.entity.ShiftStatus;
import com.plantguard.operations.shift.repository.ShiftNoteRepository;
import com.plantguard.operations.shift.service.ShiftService;
import com.plantguard.plant.dto.CreatePlantRequest;
import com.plantguard.plant.dto.PlantResponse;
import com.plantguard.plant.service.PlantService;
import com.plantguard.production.dto.CreateProductionLineRequest;
import com.plantguard.production.dto.ProductionLineResponse;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.service.ProductionLineService;
import com.plantguard.risk.entity.RiskSeverity;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class AIWorkflowIntegrationTest {

    @MockitoBean
    private AIServiceClient aiServiceClient;

    @Autowired private PlantService plantService;
    @Autowired private ProductionLineService productionLineService;
    @Autowired private MachineService machineService;
    @Autowired private ShiftService shiftService;
    @Autowired private ShiftNoteRepository shiftNoteRepository;
    @Autowired private IncidentService incidentService;
    @Autowired private AIService aiService;

    @Test
    void preservesOriginalNoteOnAiFailureAndPersistsAdvisoryPlaybookOnSuccess() {
        PlantResponse plant = plantService.createPlant(new CreatePlantRequest("PLT-AI-1", "AI Plant", "Pune", "UTC"));
        ProductionLineResponse line = productionLineService.createProductionLine(
            new CreateProductionLineRequest(plant.id(), "LINE-AI-1", "CNC Line", ProductionLineStatus.AT_RISK, 100)
        );
        MachineResponse machine = machineService.createMachine(
            new CreateMachineRequest(line.id(), "M-AI-1", "CNC 101", "CNC", MachineStatus.RUNNING, (short) 4)
        );

        Instant start = Instant.now().minusSeconds(3600);
        ShiftResponse shift = shiftService.createShift(new CreateShiftRequest(
            plant.id(), "MORNING", start, start.plusSeconds(28800), "Lead", 10, 9, ShiftStatus.ACTIVE
        ));
        ShiftNoteResponse note = shiftService.addShiftNote(shift.id(), new CreateShiftNoteRequest(
            line.id(), machine.id(), "OP-1", "CNC machine 101 vibrating",
            Instant.now().minusSeconds(60), ShiftNoteSourceType.MANUAL, Map.of()
        ));

        when(aiServiceClient.extractNotes(any()))
            .thenThrow(new AIServiceException("AI offline", HttpStatus.BAD_GATEWAY))
            .thenReturn(new FastApiExtractNotesResponse("CNC machine 101", "vibrating", "MEDIUM"));

        assertThatThrownBy(() -> aiService.extractShiftNote(note.id()))
            .isInstanceOf(AIServiceException.class);
        assertThat(shiftNoteRepository.findById(note.id()).orElseThrow().getProcessingStatus())
            .isEqualTo(ShiftNoteProcessingStatus.FAILED);
        assertThat(shiftNoteRepository.findById(note.id()).orElseThrow().getNoteText())
            .isEqualTo("CNC machine 101 vibrating");

        ShiftNoteExtractionResponse extracted = aiService.extractShiftNote(note.id());
        assertThat(extracted.asset()).isEqualTo("CNC machine 101");
        assertThat(shiftNoteRepository.findById(note.id()).orElseThrow().getProcessingStatus())
            .isEqualTo(ShiftNoteProcessingStatus.PROCESSED);

        IncidentResponse incident = incidentService.createIncident(new CreateIncidentRequest(
            line.id(), machine.id(), null, "CNC 101 vibration", "Operator reported unusual vibration",
            RiskSeverity.HIGH, "OP-1"
        ));

        when(aiServiceClient.generatePlaybook(any())).thenReturn(new FastApiPlaybookResponse(
            "Suspected bearing wear on CNC 101",
            List.of("Bearing lubrication loss"),
            List.of("20% throughput loss if unaddressed"),
            List.of("Reroute 30% batch volume to Line 2"),
            "Protects dispatch SLA"
        ));

        IncidentPlaybookResponse playbook = aiService.generateIncidentPlaybook(incident.id());
        assertThat(playbook.advisoryOnly()).isTrue();
        assertThat(aiService.getIncidentPlaybooks(incident.id())).hasSize(1);

        List<MitigationActionResponse> mitigations = incidentService.getMitigations(incident.id());
        assertThat(mitigations).hasSize(1);
        assertThat(mitigations.get(0).source()).isEqualTo(MitigationSource.AI_ADVISORY);
        assertThat(mitigations.get(0).approvalStatus()).isEqualTo(ApprovalStatus.PENDING);
    }
}
