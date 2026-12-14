package com.plantguard.plant.repository;

import com.plantguard.plant.entity.Plant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link Plant} entities.
 */
public interface PlantRepository extends JpaRepository<Plant, UUID> {

    Optional<Plant> findByCode(String code);

    boolean existsByCode(String code);
}
