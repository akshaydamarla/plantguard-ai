package com.plantguard.production.service;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.dto.CreateProductionLineRequest;
import com.plantguard.production.dto.ProductionLineResponse;
import com.plantguard.production.dto.UpdateProductionLineRequest;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for managing production lines within plants.
 */
@Service
@Transactional(readOnly = true)
public class ProductionLineService {

    private final ProductionLineRepository productionLineRepository;
    private final PlantRepository plantRepository;

    public ProductionLineService(
        ProductionLineRepository productionLineRepository,
        PlantRepository plantRepository
    ) {
        this.productionLineRepository = productionLineRepository;
        this.plantRepository = plantRepository;
    }

    @Transactional
    public ProductionLineResponse createProductionLine(CreateProductionLineRequest request) {
        Plant plant = plantRepository.findById(request.plantId())
            .orElseThrow(() -> new ResourceNotFoundException("Plant not found with id: " + request.plantId()));

        String code = request.code().trim();
        if (productionLineRepository.existsByPlantIdAndCode(plant.getId(), code)) {
            throw new DuplicateResourceException(
                "Production line already exists with code '" + code + "' in plant " + plant.getId()
            );
        }

        ProductionLineStatus status = request.status() != null ? request.status() : ProductionLineStatus.IDLE;
        int targetOutput = request.targetOutputPerHour() != null ? request.targetOutputPerHour() : 0;

        ProductionLine line = new ProductionLine(plant, code, request.name().trim(), status, targetOutput);
        return ProductionLineResponse.from(productionLineRepository.save(line));
    }

    public List<ProductionLineResponse> getProductionLines(UUID plantId) {
        List<ProductionLine> lines;
        if (plantId != null) {
            if (!plantRepository.existsById(plantId)) {
                throw new ResourceNotFoundException("Plant not found with id: " + plantId);
            }
            lines = productionLineRepository.findByPlantId(plantId);
        } else {
            lines = productionLineRepository.findAll();
        }
        return lines.stream()
            .map(ProductionLineResponse::from)
            .toList();
    }

    public ProductionLineResponse getProductionLineById(UUID id) {
        return ProductionLineResponse.from(findLine(id));
    }

    @Transactional
    public ProductionLineResponse updateProductionLine(UUID id, UpdateProductionLineRequest request) {
        ProductionLine line = findLine(id);
        line.setName(request.name().trim());
        line.setStatus(request.status());
        line.setTargetOutputPerHour(request.targetOutputPerHour());
        return ProductionLineResponse.from(productionLineRepository.save(line));
    }

    private ProductionLine findLine(UUID id) {
        return productionLineRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Production line not found with id: " + id));
    }
}
