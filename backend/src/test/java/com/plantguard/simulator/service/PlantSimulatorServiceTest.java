package com.plantguard.simulator.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.simulator.SimulationScenario;
import com.plantguard.simulator.SimulatorProperties;
import com.plantguard.simulator.dto.SimulationRunRequest;
import org.junit.jupiter.api.Test;

class PlantSimulatorServiceTest {

    @Test
    void rejectsBootstrapAndSimulationWhenDisabledByDefault() {
        SimulatorProperties properties = new SimulatorProperties();
        PlantSimulatorService service = new PlantSimulatorService(
            properties, null, null, null, null, null, null, null, null, null
        );

        assertThat(service.getStatus().enabled()).isFalse();
        assertThat(service.getStatus().schedulerEnabled()).isFalse();

        assertThatThrownBy(service::bootstrapDemoTopology)
            .isInstanceOf(InvalidRequestException.class);

        assertThatThrownBy(() ->
            service.runSimulationStep(new SimulationRunRequest(null, null, SimulationScenario.NORMAL, null, null))
        ).isInstanceOf(InvalidRequestException.class);
    }
}
