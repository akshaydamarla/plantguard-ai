package com.plantguard.telemetry.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PlantHierarchyAndTelemetryRepositoryTest {

    @Autowired
    private PlantRepository plantRepository;

    @Autowired
    private ProductionLineRepository productionLineRepository;

    @Autowired
    private MachineRepository machineRepository;

    @Autowired
    private MachineTelemetryRepository machineTelemetryRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void persistsAndQueriesHierarchyAndJsonbTelemetry() {
        Plant plant = plantRepository.save(
            new Plant("PLT-TEST-01", "Pune Assembly Plant", "Pune, MH", "Asia/Kolkata")
        );

        ProductionLine line = productionLineRepository.save(
            new ProductionLine(plant, "LINE-TEST-1", "CNC Machining Line", ProductionLineStatus.RUNNING, 120)
        );

        Machine machine = machineRepository.save(
            new Machine(line, "M-TEST-204", "CNC Spindle #4", "CNC_MILL", MachineStatus.RUNNING, (short) 5)
        );

        Instant earlier = Instant.parse("2026-12-14T10:00:00Z");
        Instant latest = Instant.parse("2026-12-14T10:05:00Z");

        MachineTelemetry firstReading = new MachineTelemetry(machine, earlier);
        firstReading.setTemperatureC(new BigDecimal("68.50"));
        firstReading.setVibrationMmS(new BigDecimal("2.150"));
        firstReading.setOutputUnitsPerHour(115);
        firstReading.setRawPayload(Map.of("sensorFirmware", "v1.4", "unit", "metric"));
        machineTelemetryRepository.save(firstReading);

        MachineTelemetry latestReading = new MachineTelemetry(machine, latest);
        latestReading.setTemperatureC(new BigDecimal("84.25"));
        latestReading.setVibrationMmS(new BigDecimal("5.420"));
        latestReading.setPressureBar(new BigDecimal("6.80"));
        latestReading.setMotorCurrentA(new BigDecimal("18.40"));
        latestReading.setSpindleSpeedRpm(4200);
        latestReading.setPowerKw(new BigDecimal("12.35"));
        latestReading.setOutputUnitsPerHour(84);
        latestReading.setSourceType(TelemetrySourceType.SIMULATOR);
        latestReading.setQualityStatus(TelemetryQualityStatus.VALID);
        latestReading.setRawPayload(Map.of("bearingAlert", true, "sampleWindowSec", 10));
        machineTelemetryRepository.save(latestReading);

        entityManager.flush();
        entityManager.clear();

        assertThat(plantRepository.findByCode("PLT-TEST-01"))
            .isPresent()
            .get()
            .satisfies(found -> {
                assertThat(found.getTimezone()).isEqualTo("Asia/Kolkata");
                assertThat(found.getCreatedAt()).isNotNull();
            });

        assertThat(productionLineRepository.findByPlantIdAndCode(plant.getId(), "LINE-TEST-1"))
            .isPresent()
            .get()
            .extracting(ProductionLine::getTargetOutputPerHour)
            .isEqualTo(120);

        assertThat(machineRepository.findByProductionLineIdAndCode(line.getId(), "M-TEST-204"))
            .isPresent()
            .get()
            .extracting(Machine::getCriticalityLevel)
            .isEqualTo((short) 5);

        assertThat(machineTelemetryRepository.findFirstByMachineIdOrderByRecordedAtDesc(machine.getId()))
            .isPresent()
            .get()
            .satisfies(found -> {
                assertThat(found.getRecordedAt()).isEqualTo(latest);
                assertThat(found.getTemperatureC()).isEqualByComparingTo("84.25");
                assertThat(found.getVibrationMmS()).isEqualByComparingTo("5.420");
                assertThat(found.getRawPayload()).containsEntry("bearingAlert", true);
            });

        List<MachineTelemetry> recent = machineTelemetryRepository.findByMachineIdOrderByRecordedAtDesc(
            machine.getId(),
            PageRequest.of(0, 10)
        );
        assertThat(recent).hasSize(2);
        assertThat(recent.get(0).getRecordedAt()).isEqualTo(latest);
        assertThat(recent.get(1).getRecordedAt()).isEqualTo(earlier);
    }
}
