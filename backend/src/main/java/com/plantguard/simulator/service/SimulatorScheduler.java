package com.plantguard.simulator.service;

import com.plantguard.simulator.SimulationScenario;
import com.plantguard.simulator.dto.SimulationRunRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Optional background ticker for continuous simulation; inactive unless both
 * {@code plantguard.simulator.enabled=true} and {@code plantguard.simulator.scheduler-enabled=true}.
 */
@Component
@ConditionalOnProperty(
    prefix = "plantguard.simulator",
    name = {"enabled", "scheduler-enabled"},
    havingValue = "true"
)
public class SimulatorScheduler {

    private static final Logger log = LoggerFactory.getLogger(SimulatorScheduler.class);

    private final PlantSimulatorService simulatorService;

    public SimulatorScheduler(PlantSimulatorService simulatorService) {
        this.simulatorService = simulatorService;
    }

    @Scheduled(fixedDelayString = "${plantguard.simulator.step-interval-ms:10000}")
    public void tick() {
        try {
            simulatorService.runSimulationStep(new SimulationRunRequest(
                null,
                null,
                SimulationScenario.NORMAL,
                null,
                null
            ));
        } catch (RuntimeException ex) {
            log.debug("Scheduled simulation tick skipped: {}", ex.getMessage());
        }
    }
}
