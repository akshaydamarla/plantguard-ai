package com.plantguard.machine.service;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.machine.dto.CreateMachineRequest;
import com.plantguard.machine.dto.MachineResponse;
import com.plantguard.machine.dto.UpdateMachineRequest;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.repository.ProductionLineRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for managing machines assigned to production lines.
 */
@Service
@Transactional(readOnly = true)
public class MachineService {

    private final MachineRepository machineRepository;
    private final ProductionLineRepository productionLineRepository;

    public MachineService(
        MachineRepository machineRepository,
        ProductionLineRepository productionLineRepository
    ) {
        this.machineRepository = machineRepository;
        this.productionLineRepository = productionLineRepository;
    }

    @Transactional
    public MachineResponse createMachine(CreateMachineRequest request) {
        ProductionLine line = productionLineRepository.findById(request.productionLineId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Production line not found with id: " + request.productionLineId()
            ));

        String code = request.code().trim();
        if (machineRepository.existsByProductionLineIdAndCode(line.getId(), code)) {
            throw new DuplicateResourceException(
                "Machine already exists with code '" + code + "' on production line " + line.getId()
            );
        }

        String machineType = request.machineType() == null ? null : request.machineType().trim();
        MachineStatus status = request.status() != null ? request.status() : MachineStatus.IDLE;
        short criticality = request.criticalityLevel() != null ? request.criticalityLevel() : (short) 3;

        Machine machine = new Machine(line, code, request.name().trim(), machineType, status, criticality);
        return MachineResponse.from(machineRepository.save(machine));
    }

    public List<MachineResponse> getMachines(UUID productionLineId) {
        List<Machine> machines;
        if (productionLineId != null) {
            if (!productionLineRepository.existsById(productionLineId)) {
                throw new ResourceNotFoundException("Production line not found with id: " + productionLineId);
            }
            machines = machineRepository.findByProductionLineId(productionLineId);
        } else {
            machines = machineRepository.findAll();
        }
        return machines.stream()
            .map(MachineResponse::from)
            .toList();
    }

    public MachineResponse getMachineById(UUID id) {
        return MachineResponse.from(findMachine(id));
    }

    @Transactional
    public MachineResponse updateMachine(UUID id, UpdateMachineRequest request) {
        Machine machine = findMachine(id);

        if (request.productionLineId() != null
            && !request.productionLineId().equals(machine.getProductionLine().getId())) {
            ProductionLine targetLine = productionLineRepository.findById(request.productionLineId())
                .orElseThrow(() -> new ResourceNotFoundException(
                    "Production line not found with id: " + request.productionLineId()
                ));

            UUID currentPlantId = machine.getProductionLine().getPlant().getId();
            UUID targetPlantId = targetLine.getPlant().getId();
            if (!currentPlantId.equals(targetPlantId)) {
                throw new InvalidRequestException(
                    "Cannot reassign machine to a production line belonging to a different plant"
                );
            }

            if (machineRepository.existsByProductionLineIdAndCode(targetLine.getId(), machine.getCode())) {
                throw new DuplicateResourceException(
                    "Machine already exists with code '" + machine.getCode()
                        + "' on production line " + targetLine.getId()
                );
            }

            machine.setProductionLine(targetLine);
        }

        machine.setName(request.name().trim());
        machine.setMachineType(request.machineType() == null ? null : request.machineType().trim());
        machine.setStatus(request.status());
        machine.setCriticalityLevel(request.criticalityLevel());
        return MachineResponse.from(machineRepository.save(machine));
    }

    private Machine findMachine(UUID id) {
        return machineRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + id));
    }
}
