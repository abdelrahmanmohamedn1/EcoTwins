package com.ecotwins.demo.integration;

import com.ecotwins.demo.evaluation.EvaluationMetricKeys;
import com.ecotwins.demo.model.*;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PriorPhaseScenarioMetricAdapterTest {

    @Test
    void derivesAvailableOmitsUnsupported() {
        LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
        InMemoryTwinViewSource twin = new InMemoryTwinViewSource();
        twin.setTrafficAvailable(DemoTestFixtures.trafficView(T));
        twin.setEmissionsAvailable(DemoTestFixtures.emissionView(T));
        InMemoryRescueViewSource rescue = new InMemoryRescueViewSource();
        rescue.setRescueCases(List.of(rescueCase("AE1", "RESOLVED", java.time.Duration.ofMinutes(5))));
        PriorPhaseScenarioMetricAdapter adapter = new PriorPhaseScenarioMetricAdapter(twin, new InMemoryControlViewSource(), new InMemoryEmergencyViewSource(), rescue);
        var run = DemoTestFixtures.scenarioRun("R", "S", RunStatus.COMPLETED);
        var metrics = adapter.scenarioMetrics(run, T, T.plusHours(1));
        assertTrue(metrics.containsKey(EvaluationMetricKeys.AVERAGE_SPEED_KPH));
        assertTrue(metrics.containsKey(EvaluationMetricKeys.IDLE_CO2_GRAMS));
        assertTrue(metrics.containsKey(EvaluationMetricKeys.RESOLVED_EMERGENCIES));
        assertTrue(metrics.containsKey(EvaluationMetricKeys.RESCUE_TIME_SECONDS));
        // unsupported omitted, not zero-filled
        assertFalse(metrics.containsKey(EvaluationMetricKeys.SIGNAL_DELAY_SECONDS));
    }

    private RescueCaseView rescueCase(String id, String state, java.time.Duration rescueTime) {
        return new RescueCaseView(id, "R", "S", "HIGH", state, null, List.of(), null, null, List.of(), rescueTime, null, "RESOLVED", null, null);
    }
}
