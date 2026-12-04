package com.ecotwins.demo.scenario;

import com.ecotwins.demo.model.*;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioHardeningSnapshotTest {

    @Test
    void repeatedFailuresNoFabricatedSuccess() {
        LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
        TwinViewSource throwing = new TwinViewSource() {
            @Override public ViewAvailability<TrafficView> trafficView(LocalDateTime n) { throw new RuntimeException("x"); }
            @Override public ViewAvailability<EmissionView> emissionView(LocalDateTime n) { throw new RuntimeException("x"); }
            @Override public LocalDateTime currentSimulatedTime() { return T; }
        };
        IntegrationViewService svc = new IntegrationViewService(throwing, new InMemoryForecastViewSource(), new InMemoryControlViewSource(),
                new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(), new InMemorySecurityViewSource(), null);
        var run = DemoTestFixtures.scenarioRun("R", "S", RunStatus.RUNNING);
        var v1 = svc.snapshot(run, T);
        var v2 = svc.snapshot(run, T);
        assertEquals(DataAvailability.FAILED, v1.traffic().availability());
        assertEquals(DataAvailability.FAILED, v2.traffic().availability());
        assertNull(v1.traffic().value());
        assertNull(v2.traffic().value());
    }
}
