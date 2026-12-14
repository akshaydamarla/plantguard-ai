package com.plantguard.operations.shift.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.operations.shift.dto.CreateShiftAssignmentRequest;
import com.plantguard.operations.shift.dto.CreateShiftNoteRequest;
import com.plantguard.operations.shift.dto.CreateShiftRequest;
import com.plantguard.operations.shift.dto.ShiftNoteResponse;
import com.plantguard.operations.shift.entity.Shift;
import com.plantguard.operations.shift.entity.ShiftNote;
import com.plantguard.operations.shift.entity.ShiftNoteProcessingStatus;
import com.plantguard.operations.shift.entity.ShiftNoteSourceType;
import com.plantguard.operations.shift.entity.ShiftStatus;
import com.plantguard.operations.shift.repository.ShiftAssignmentRepository;
import com.plantguard.operations.shift.repository.ShiftNoteRepository;
import com.plantguard.operations.shift.repository.ShiftRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ShiftServiceTest {

    @Mock
    private ShiftRepository shiftRepository;
    @Mock
    private ShiftAssignmentRepository shiftAssignmentRepository;
    @Mock
    private ShiftNoteRepository shiftNoteRepository;
    @Mock
    private PlantRepository plantRepository;
    @Mock
    private ProductionLineRepository productionLineRepository;
    @Mock
    private MachineRepository machineRepository;

    @InjectMocks
    private ShiftService shiftService;

    @Test
    void createShiftRejectsEndBeforeStart() {
        Instant now = Instant.now();
        assertThatThrownBy(() ->
            shiftService.createShift(new CreateShiftRequest(
                UUID.randomUUID(), "MORNING", now, now.minusSeconds(60), "Ravi", 10, 9, ShiftStatus.ACTIVE
            ))
        ).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void addAssignmentRejectsCrossPlantProductionLine() {
        UUID plant1Id = UUID.randomUUID();
        UUID plant2Id = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();

        Plant plant1 = new Plant("PLT-1", "Plant 1", "Pune", "UTC");
        ReflectionTestUtils.setField(plant1, "id", plant1Id);
        Plant plant2 = new Plant("PLT-2", "Plant 2", "Chennai", "UTC");
        ReflectionTestUtils.setField(plant2, "id", plant2Id);

        Shift shift = new Shift(plant1, "MORNING", Instant.now(), Instant.now().plusSeconds(28800), "Lead", 8, 8, ShiftStatus.ACTIVE);
        ReflectionTestUtils.setField(shift, "id", shiftId);
        ProductionLine line = new ProductionLine(plant2, "LINE-9", "Line 9", ProductionLineStatus.RUNNING, 100);
        ReflectionTestUtils.setField(line, "id", lineId);

        when(shiftRepository.findById(shiftId)).thenReturn(Optional.of(shift));
        when(productionLineRepository.findById(lineId)).thenReturn(Optional.of(line));

        assertThatThrownBy(() ->
            shiftService.addAssignment(shiftId, new CreateShiftAssignmentRequest(lineId, "OP-1", "OPERATOR", "CNC", null))
        ).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void addAssignmentRejectsDuplicateOperatorOnShift() {
        UUID plantId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        Plant plant = new Plant("PLT-1", "Plant 1", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", plantId);
        Shift shift = new Shift(plant, "MORNING", Instant.now(), Instant.now().plusSeconds(28800), "Lead", 8, 8, ShiftStatus.ACTIVE);
        ReflectionTestUtils.setField(shift, "id", shiftId);
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line 1", ProductionLineStatus.RUNNING, 100);
        ReflectionTestUtils.setField(line, "id", lineId);

        when(shiftRepository.findById(shiftId)).thenReturn(Optional.of(shift));
        when(productionLineRepository.findById(lineId)).thenReturn(Optional.of(line));
        when(shiftAssignmentRepository.existsByShiftIdAndOperatorCode(shiftId, "OP-1")).thenReturn(true);

        assertThatThrownBy(() ->
            shiftService.addAssignment(shiftId, new CreateShiftAssignmentRequest(lineId, "OP-1", "OPERATOR", "CNC", null))
        ).isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void addShiftNoteCapturesPendingNoteWithMachineValidation() {
        UUID plantId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        UUID machineId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();

        Plant plant = new Plant("PLT-1", "Plant 1", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", plantId);
        Shift shift = new Shift(plant, "MORNING", Instant.now(), Instant.now().plusSeconds(28800), "Lead", 8, 8, ShiftStatus.ACTIVE);
        ReflectionTestUtils.setField(shift, "id", shiftId);
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line 1", ProductionLineStatus.RUNNING, 100);
        ReflectionTestUtils.setField(line, "id", lineId);
        Machine machine = new Machine(line, "M-101", "CNC 101", "CNC", MachineStatus.RUNNING, (short) 4);
        ReflectionTestUtils.setField(machine, "id", machineId);

        when(shiftRepository.findById(shiftId)).thenReturn(Optional.of(shift));
        when(productionLineRepository.findById(lineId)).thenReturn(Optional.of(line));
        when(machineRepository.findById(machineId)).thenReturn(Optional.of(machine));
        when(shiftNoteRepository.save(any(ShiftNote.class))).thenAnswer(inv -> {
            ShiftNote saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", noteId);
            return saved;
        });

        ShiftNoteResponse note = shiftService.addShiftNote(
            shiftId,
            new CreateShiftNoteRequest(
                lineId,
                machineId,
                "SUP-12",
                "CNC machine 101 is vibrating unusually.",
                Instant.now().minusSeconds(30),
                ShiftNoteSourceType.MANUAL,
                Map.of("channel", "tablet")
            )
        );

        assertThat(note.id()).isEqualTo(noteId);
        assertThat(note.processingStatus()).isEqualTo(ShiftNoteProcessingStatus.PENDING);
        assertThat(note.noteText()).isEqualTo("CNC machine 101 is vibrating unusually.");
    }
}
