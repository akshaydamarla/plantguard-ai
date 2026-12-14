package com.plantguard.plant.service;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.plant.dto.CreatePlantRequest;
import com.plantguard.plant.dto.PlantResponse;
import com.plantguard.plant.dto.UpdatePlantRequest;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for managing manufacturing plants.
 */
@Service
@Transactional(readOnly = true)
public class PlantService {

    private final PlantRepository plantRepository;

    public PlantService(PlantRepository plantRepository) {
        this.plantRepository = plantRepository;
    }

    @Transactional
    public PlantResponse createPlant(CreatePlantRequest request) {
        String code = request.code().trim();
        if (plantRepository.existsByCode(code)) {
            throw new DuplicateResourceException("Plant already exists with code: " + code);
        }

        String timezone = (request.timezone() == null || request.timezone().isBlank())
            ? "UTC"
            : request.timezone().trim();
        String location = request.location() == null ? null : request.location().trim();

        Plant plant = new Plant(code, request.name().trim(), location, timezone);
        return PlantResponse.from(plantRepository.save(plant));
    }

    public List<PlantResponse> getAllPlants() {
        return plantRepository.findAll().stream()
            .map(PlantResponse::from)
            .toList();
    }

    public PlantResponse getPlantById(UUID id) {
        return PlantResponse.from(findPlant(id));
    }

    public PlantResponse getPlantByCode(String code) {
        String normalizedCode = code.trim();
        Plant plant = plantRepository.findByCode(normalizedCode)
            .orElseThrow(() -> new ResourceNotFoundException("Plant not found with code: " + normalizedCode));
        return PlantResponse.from(plant);
    }

    @Transactional
    public PlantResponse updatePlant(UUID id, UpdatePlantRequest request) {
        Plant plant = findPlant(id);
        plant.setName(request.name().trim());
        plant.setLocation(request.location() == null ? null : request.location().trim());
        plant.setTimezone(request.timezone().trim());
        return PlantResponse.from(plantRepository.save(plant));
    }

    private Plant findPlant(UUID id) {
        return plantRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Plant not found with id: " + id));
    }
}
