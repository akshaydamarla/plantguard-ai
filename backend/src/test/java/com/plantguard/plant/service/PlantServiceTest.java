package com.plantguard.plant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.plant.dto.CreatePlantRequest;
import com.plantguard.plant.dto.PlantResponse;
import com.plantguard.plant.dto.UpdatePlantRequest;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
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
class PlantServiceTest {

    @Mock
    private PlantRepository plantRepository;

    @InjectMocks
    private PlantService plantService;

    @Test
    void createPlantDefaultsTimezoneToUtcAndTrimsFields() {
        CreatePlantRequest request = new CreatePlantRequest(" PLT-01 ", " Pune Plant ", " Pune ", " ");
        UUID plantId = UUID.randomUUID();

        when(plantRepository.existsByCode("PLT-01")).thenReturn(false);
        when(plantRepository.save(any(Plant.class))).thenAnswer(inv -> {
            Plant saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", plantId);
            return saved;
        });

        PlantResponse response = plantService.createPlant(request);

        assertThat(response.id()).isEqualTo(plantId);
        assertThat(response.code()).isEqualTo("PLT-01");
        assertThat(response.name()).isEqualTo("Pune Plant");
        assertThat(response.location()).isEqualTo("Pune");
        assertThat(response.timezone()).isEqualTo("UTC");
    }

    @Test
    void createPlantThrowsDuplicateWhenCodeExists() {
        when(plantRepository.existsByCode("PLT-01")).thenReturn(true);

        assertThatThrownBy(() ->
            plantService.createPlant(new CreatePlantRequest("PLT-01", "Pune Plant", null, "Asia/Kolkata"))
        )
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessageContaining("PLT-01");

        verify(plantRepository, never()).save(any());
    }

    @Test
    void getPlantByIdAndCodeReturnMappedResponses() {
        UUID plantId = UUID.randomUUID();
        Plant plant = new Plant("PLT-02", "Chennai Plant", "Chennai", "Asia/Kolkata");
        ReflectionTestUtils.setField(plant, "id", plantId);

        when(plantRepository.findById(plantId)).thenReturn(Optional.of(plant));
        when(plantRepository.findByCode("PLT-02")).thenReturn(Optional.of(plant));
        when(plantRepository.findAll()).thenReturn(List.of(plant));

        assertThat(plantService.getPlantById(plantId).code()).isEqualTo("PLT-02");
        assertThat(plantService.getPlantByCode(" PLT-02 ").id()).isEqualTo(plantId);
        assertThat(plantService.getAllPlants()).hasSize(1);
    }

    @Test
    void getPlantThrowsNotFoundWhenMissing() {
        UUID missingId = UUID.randomUUID();
        when(plantRepository.findById(missingId)).thenReturn(Optional.empty());
        when(plantRepository.findByCode("MISSING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> plantService.getPlantById(missingId))
            .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> plantService.getPlantByCode("MISSING"))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updatePlantUpdatesAllowedFields() {
        UUID plantId = UUID.randomUUID();
        Plant existing = new Plant("PLT-01", "Old Name", "Old Loc", "UTC");
        ReflectionTestUtils.setField(existing, "id", plantId);

        when(plantRepository.findById(plantId)).thenReturn(Optional.of(existing));
        when(plantRepository.save(existing)).thenReturn(existing);

        PlantResponse updated = plantService.updatePlant(
            plantId,
            new UpdatePlantRequest(" New Name ", " New Loc ", " Asia/Kolkata ")
        );

        assertThat(updated.name()).isEqualTo("New Name");
        assertThat(updated.location()).isEqualTo("New Loc");
        assertThat(updated.timezone()).isEqualTo("Asia/Kolkata");
    }
}
