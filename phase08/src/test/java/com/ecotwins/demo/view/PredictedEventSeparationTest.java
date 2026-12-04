package com.ecotwins.demo.view;

import com.ecotwins.demo.model.*;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PredictedEventSeparationTest {

    @Test
    void predictedEventsOnlyForecastNeverEmergencyOrRescue() {
        LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
        InMemoryForecastViewSource fc = new InMemoryForecastViewSource();
        fc.setPredictedEvents(java.util.List.of(DemoTestFixtures.predictedEvent("PE-1", "SEG-1", T)));
        InMemoryEmergencyViewSource em = new InMemoryEmergencyViewSource(); // no emergencies
        InMemoryRescueViewSource rescue = new InMemoryRescueViewSource();

        IntegrationViewService svc = new IntegrationViewService(new InMemoryTwinViewSource(), fc, new InMemoryControlViewSource(),
                em, rescue, new InMemorySecurityViewSource(), null);
        IntegratedView v = svc.snapshot(DemoTestFixtures.scenarioRun("R", "S", RunStatus.RUNNING), T);

        assertEquals(1, v.predictedEvents().value().size());
        assertTrue(v.activeEmergencies().value().isEmpty()); // predicted event did not create emergency
        assertTrue(v.rescueCases().value().isEmpty());
        assertTrue(v.reports().value().isEmpty());
    }
}
