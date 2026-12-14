package com.plantguard.operations.shift.service;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.operations.shift.dto.CreateShiftAssignmentRequest;
import com.plantguard.operations.shift.dto.CreateShiftNoteRequest;
import com.plantguard.operations.shift.dto.CreateShiftRequest;
import com.plantguard.operations.shift.dto.ShiftAssignmentResponse;
import com.plantguard.operations.shift.dto.ShiftNoteResponse;
import com.plantguard.operations.shift.dto.ShiftResponse;
import com.plantguard.operations.shift.entity.AttendanceStatus;
import com.plantguard.operations.shift.entity.Shift;
import com.plantguard.operations.shift.entity.ShiftAssignment;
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
import com.plantguard.production.repository.ProductionLineRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for shifts, operator assignments, and shift notes.
 */
@Service
@Transactional(readOnly = true)
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ShiftNoteRepository shiftNoteRepository;
    private final PlantRepository plantRepository;
    private final ProductionLineRepository productionLineRepository;
    private final MachineRepository machineRepository;

    public ShiftService(
        ShiftRepository shiftRepository,
        ShiftAssignmentRepository shiftAssignmentRepository,
        ShiftNoteRepository shiftNoteRepository,
        PlantRepository plantRepository,
        ProductionLineRepository productionLineRepository,
        MachineRepository machineRepository
    ) {
        this.shiftRepository = shiftRepository;
        this.shiftAssignmentRepository = shiftAssignmentRepository;
        this.shiftNoteRepository = shiftNoteRepository;
        this.plantRepository = plantRepository;
        this.productionLineRepository = productionLineRepository;
        this.machineRepository = machineRepository;
    }

    @Transactional
    public ShiftResponse createShift(CreateShiftRequest request) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new InvalidRequestException("Shift endsAt must be strictly after startsAt");
        }
        Plant plant = plantRepository.findById(request.plantId())
            .orElseThrow(() -> new ResourceNotFoundException("Plant not found with id: " + request.plantId()));

        String shiftCode = request.shiftCode().trim();
        if (shiftRepository.existsByPlantIdAndShiftCodeAndStartsAt(plant.getId(), shiftCode, request.startsAt())) {
            throw new DuplicateResourceException(
                "Shift already exists for plant " + plant.getId() + " with code " + shiftCode
            );
        }

        Shift shift = new Shift(
            plant,
            shiftCode,
            request.startsAt(),
            request.endsAt(),
            request.supervisorName() == null ? null : request.supervisorName().trim(),
            request.plannedOperatorCount(),
            request.actualOperatorCount(),
            request.status()
        );
        return ShiftResponse.from(shiftRepository.save(shift));
    }

    public List<ShiftResponse> getShifts(UUID plantId, ShiftStatus status) {
        List<Shift> shifts;
        if (plantId != null && status != null) {
            ensurePlantExists(plantId);
            shifts = shiftRepository.findByPlantIdAndStatusOrderByStartsAtDesc(plantId, status);
        } else if (plantId != null) {
            ensurePlantExists(plantId);
            shifts = shiftRepository.findByPlantIdOrderByStartsAtDesc(plantId);
        } else {
            shifts = shiftRepository.findAll();
        }
        return shifts.stream().map(ShiftResponse::from).toList();
    }

    public ShiftResponse getShiftById(UUID shiftId) {
        return ShiftResponse.from(findShift(shiftId));
    }

    @Transactional
    public ShiftAssignmentResponse addAssignment(UUID shiftId, CreateShiftAssignmentRequest request) {
        Shift shift = findShift(shiftId);
        ProductionLine line = productionLineRepository.findById(request.productionLineId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Production line not found with id: " + request.productionLineId()
            ));

        if (!line.getPlant().getId().equals(shift.getPlant().getId())) {
            throw new InvalidRequestException("Production line does not belong to the shift's plant");
        }

        String operatorCode = request.operatorCode().trim();
        if (shiftAssignmentRepository.existsByShiftIdAndOperatorCode(shift.getId(), operatorCode)) {
            throw new DuplicateResourceException(
                "Operator " + operatorCode + " is already assigned to shift " + shift.getId()
            );
        }

        ShiftAssignment assignment = new ShiftAssignment(
            shift,
            line,
            operatorCode,
            request.operatorRole().trim(),
            request.skillCode() == null ? null : request.skillCode().trim(),
            request.attendanceStatus() != null ? request.attendanceStatus() : AttendanceStatus.SCHEDULED
        );
        return ShiftAssignmentResponse.from(shiftAssignmentRepository.save(assignment));
    }

    public List<ShiftAssignmentResponse> getAssignments(UUID shiftId) {
        findShift(shiftId);
        return shiftAssignmentRepository.findByShiftId(shiftId).stream()
            .map(ShiftAssignmentResponse::from)
            .toList();
    }

    @Transactional
    public ShiftNoteResponse addShiftNote(UUID shiftId, CreateShiftNoteRequest request) {
        Shift shift = findShift(shiftId);

        ProductionLine line = null;
        if (request.productionLineId() != null) {
            line = productionLineRepository.findById(request.productionLineId())
                .orElseThrow(() -> new ResourceNotFoundException(
                    "Production line not found with id: " + request.productionLineId()
                ));
            if (!line.getPlant().getId().equals(shift.getPlant().getId())) {
                throw new InvalidRequestException("Production line does not belong to the shift's plant");
            }
        }

        Machine machine = null;
        if (request.machineId() != null) {
            machine = machineRepository.findById(request.machineId())
                .orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + request.machineId()));
            if (line != null && !machine.getProductionLine().getId().equals(line.getId())) {
                throw new InvalidRequestException("Machine does not belong to the specified production line");
            }
            if (!machine.getProductionLine().getPlant().getId().equals(shift.getPlant().getId())) {
                throw new InvalidRequestException("Machine does not belong to the shift's plant");
            }
        }

        ShiftNote note = new ShiftNote(
            shift,
            line,
            machine,
            request.authorReference() == null ? null : request.authorReference().trim(),
            request.noteText().trim(),
            request.notedAt() != null ? request.notedAt() : Instant.now(),
            request.sourceType() != null ? request.sourceType() : ShiftNoteSourceType.MANUAL,
            request.rawPayload()
        );
        return ShiftNoteResponse.from(shiftNoteRepository.save(note));
    }

    public List<ShiftNoteResponse> getNotesForShift(UUID shiftId) {
        findShift(shiftId);
        return shiftNoteRepository.findByShiftIdOrderByNotedAtDesc(shiftId).stream()
            .map(ShiftNoteResponse::from)
            .toList();
    }

    public List<ShiftNoteResponse> getNotes(ShiftNoteProcessingStatus processingStatus, UUID productionLineId) {
        List<ShiftNote> notes;
        if (productionLineId != null) {
            if (!productionLineRepository.existsById(productionLineId)) {
                throw new ResourceNotFoundException("Production line not found with id: " + productionLineId);
            }
            notes = shiftNoteRepository.findByProductionLineIdOrderByNotedAtDesc(productionLineId);
        } else if (processingStatus != null) {
            notes = shiftNoteRepository.findByProcessingStatusOrderByNotedAtDesc(processingStatus);
        } else {
            notes = shiftNoteRepository.findAll();
        }
        return notes.stream().map(ShiftNoteResponse::from).toList();
    }

    private Shift findShift(UUID shiftId) {
        return shiftRepository.findById(shiftId)
            .orElseThrow(() -> new ResourceNotFoundException("Shift not found with id: " + shiftId));
    }

    private void ensurePlantExists(UUID plantId) {
        if (!plantRepository.existsById(plantId)) {
            throw new ResourceNotFoundException("Plant not found with id: " + plantId);
        }
    }
}
