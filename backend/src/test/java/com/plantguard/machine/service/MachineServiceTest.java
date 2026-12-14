package com.plantguard.machine.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.machine.dto.CreateMachineRequest;
import com.plantguard.machine.dto.MachineResponse;
import com.plantguard.machine.dto.UpdateMachineRequest;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MachineServiceTest {

    @Mock
    private MachineRepository machineRepository;

    @Mock
    private ProductionLineRepository productionLineRepository;

    @InjectMocks
    private MachineService machineService;

    @Test
    void createMachineDefaultsStatusAndCriticality() {
        UUID lineId = UUID.randomUUID();
        UUID machineId = UUID.randomUUID();
        ProductionLine line = createLine(UUID.randomUUID(), lineId, "LINE-1");

        when(productionLineRepository.findById(lineId)).thenReturn(Optional.of(line));
        when(machineRepository.existsByProductionLineIdAndCode(lineId, "M-204")).thenReturn(false);
        when(machineRepository.save(any(Machine.class))).thenAnswer(inv -> {
            Machine saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", machineId);
            return saved;
        });

        MachineResponse response = machineService.createMachine(
            new CreateMachineRequest(lineId, " M-204 ", " CNC Spindle ", " CNC ", null, null)
        );

        assertThat(response.id()).isEqualTo(machineId);
        assertThat(response.productionLineId()).isEqualTo(lineId);
        assertThat(response.productionLineCode()).isEqualTo("LINE-1");
        assertThat(response.status()).isEqualTo(MachineStatus.IDLE);
        assertThat(response.criticalityLevel()).isEqualTo((short) 3);
    }

    @Test
    void createMachineThrowsDuplicateWhenCodeExistsOnLine() {
        UUID lineId = UUID.randomUUID();
        ProductionLine line = createLine(UUID.randomUUID(), lineId, "LINE-1");

        when(productionLineRepository.findById(lineId)).thenReturn(Optional.of(line));
        when(machineRepository.existsByProductionLineIdAndCode(lineId, "M-204")).thenReturn(true);

        assertThatThrownBy(() ->
            machineService.createMachine(
                new CreateMachineRequest(lineId, "M-204", "CNC Spindle", "CNC", MachineStatus.RUNNING, (short) 4)
            )
        ).isInstanceOf(DuplicateResourceException.class);

        verify(machineRepository, never()).save(any());
    }

    @Test
    void getMachinesByLineThrowsNotFoundWhenLineMissing() {
        UUID missingLineId = UUID.randomUUID();
        when(productionLineRepository.existsById(missingLineId)).thenReturn(false);

        assertThatThrownBy(() -> machineService.getMachines(missingLineId))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateMachineRejectsCrossPlantReassignment() {
        UUID plant1Id = UUID.randomUUID();
        UUID plant2Id = UUID.randomUUID();
        UUID line1Id = UUID.randomUUID();
        UUID line2Id = UUID.randomUUID();
        UUID machineId = UUID.randomUUID();

        ProductionLine currentLine = createLine(plant1Id, line1Id, "LINE-1");
        ProductionLine otherPlantLine = createLine(plant2Id, line2Id, "LINE-OTHER");

        Machine machine = new Machine(currentLine, "M-204", "CNC", "CNC", MachineStatus.RUNNING, (short) 4);
        ReflectionTestUtils.setField(machine, "id", machineId);

        when(machineRepository.findById(machineId)).thenReturn(Optional.of(machine));
        when(productionLineRepository.findById(line2Id)).thenReturn(Optional.of(otherPlantLine));

        assertThatThrownBy(() ->
            machineService.updateMachine(
                machineId,
                new UpdateMachineRequest(line2Id, "CNC Updated", "CNC", MachineStatus.RUNNING, (short) 5)
            )
        )
            .isInstanceOf(InvalidRequestException.class)
            .hasMessageContaining("different plant");

        verify(machineRepository, never()).save(any());
    }

    @Test
    void updateMachineAllowsReassignmentWithinSamePlant() {
        UUID plantId = UUID.randomUUID();
        UUID line1Id = UUID.randomUUID();
        UUID line2Id = UUID.randomUUID();
        UUID machineId = UUID.randomUUID();

        ProductionLine line1 = createLine(plantId, line1Id, "LINE-1");
        ProductionLine line2 = createLine(plantId, line2Id, "LINE-2");

        Machine machine = new Machine(line1, "M-204", "CNC", "CNC", MachineStatus.RUNNING, (short) 4);
        ReflectionTestUtils.setField(machine, "id", machineId);

        when(machineRepository.findById(machineId)).thenReturn(Optional.of(machine));
        when(productionLineRepository.findById(line2Id)).thenReturn(Optional.of(line2));
        when(machineRepository.existsByProductionLineIdAndCode(line2Id, "M-204")).thenReturn(false);
        when(machineRepository.save(machine)).thenReturn(machine);
        when(productionLineRepository.existsById(line2Id)).thenReturn(true);
        when(machineRepository.findByProductionLineId(line2Id)).thenReturn(List.of(machine));

        MachineResponse updated = machineService.updateMachine(
            machineId,
            new UpdateMachineRequest(line2Id, "CNC Reassigned", "CNC_5AXIS", MachineStatus.MAINTENANCE, (short) 5)
        );

        assertThat(updated.productionLineId()).isEqualTo(line2Id);
        assertThat(updated.productionLineCode()).isEqualTo("LINE-2");
        assertThat(updated.status()).isEqualTo(MachineStatus.MAINTENANCE);
        assertThat(machineService.getMachines(line2Id)).hasSize(1);
    }

    private ProductionLine createLine(UUID plantId, UUID lineId, String lineCode) {
        Plant plant = new Plant("PLT-" + plantId.toString().substring(0, 4), "Plant", "Loc", "UTC");
        ReflectionTestUtils.setField(plant, "id", plantId);
        ProductionLine line = new ProductionLine(plant, lineCode, "Line " + lineCode, ProductionLineStatus.RUNNING, 100);
        ReflectionTestUtils.setField(line, "id", lineId);
        return line;
    }
}
