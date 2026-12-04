package com.ecotwins.demo.snapshot;

import com.ecotwins.demo.model.*;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class IntegrationViewServiceTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    private IntegrationViewService service(TwinViewSource twin) {
        return new IntegrationViewService(twin, new InMemoryForecastViewSource(), new InMemoryControlViewSource(),
                new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(), new InMemorySecurityViewSource(), null);
    }

    private ScenarioRun run() {
        return DemoTestFixtures.scenarioRun("RUN-1", "SCN-X", RunStatus.RUNNING).withWarning("prior warning");
    }

    @Test
    void allSectionsPopulate() {
        InMemoryTwinViewSource twin = new InMemoryTwinViewSource();
        twin.setTrafficAvailable(DemoTestFixtures.trafficView(T));
        twin.setEmissionsAvailable(DemoTestFixtures.emissionView(T));
        InMemoryForecastViewSource fc = new InMemoryForecastViewSource();
        fc.setForecastAvailable(DemoTestFixtures.forecastView(T));
        fc.setPredictedEvents(java.util.List.of(DemoTestFixtures.predictedEvent("E1", "SEG-1", T)));
        InMemoryControlViewSource control = new InMemoryControlViewSource();
        control.addProposal(DemoTestFixtures.proposal("P1"));
        control.addCommand(DemoTestFixtures.command("C1", "PASSED", "APPLIED"));
        InMemoryEmergencyViewSource em = new InMemoryEmergencyViewSource();
        em.addReport(DemoTestFixtures.report("R1"));
        em.addActiveEmergency(DemoTestFixtures.activeEmergency("AE1"));
        InMemoryRescueViewSource rescue = new InMemoryRescueViewSource();
        rescue.setUrgencyOrder(DemoTestFixtures.urgencyOrder(T));
        rescue.addRescueCase(DemoTestFixtures.rescueCase("AE1", "DISPATCHED"));
        InMemorySecurityViewSource sec = new InMemorySecurityViewSource();
        sec.addEvent(DemoTestFixtures.securityEvent("SE1", com.ecotwins.demo.security.SecurityEventType.SENDER_AUTHENTICATION, com.ecotwins.demo.security.VerificationOutcome.PASSED));

        IntegrationViewService svc = new IntegrationViewService(twin, fc, control, em, rescue, sec, null);
        IntegratedView v = svc.snapshot(run(), T);

        assertEquals("RUN-1", v.runId());
        assertEquals(RunStatus.RUNNING, v.runStatus());
        assertTrue(v.traffic().isAvailable());
        assertTrue(v.emissions().isAvailable());
        assertTrue(v.forecast().isAvailable());
        assertTrue(v.predictedEvents().isAvailable());
        assertTrue(v.proposals().isAvailable());
        assertTrue(v.commands().isAvailable());
        assertTrue(v.reports().isAvailable());
        assertTrue(v.activeEmergencies().isAvailable());
        assertTrue(v.urgencyOrder().isAvailable());
        assertTrue(v.rescueCases().isAvailable());
        assertTrue(v.security().isAvailable());
        assertTrue(v.warnings().contains("prior warning"));
    }

    @Test
    void sourceFailureBecomesFailedWithoutDroppingOthers() {
        TwinViewSource throwing = new TwinViewSource() {
            @Override public ViewAvailability<TrafficView> trafficView(LocalDateTime n) { throw new RuntimeException("boom"); }
            @Override public ViewAvailability<EmissionView> emissionView(LocalDateTime n) { return ViewAvailability.available(DemoTestFixtures.emissionView(n), n); }
            @Override public LocalDateTime currentSimulatedTime() { return T; }
        };
        IntegrationViewService svc = service(throwing);
        IntegratedView v = svc.snapshot(run(), T);
        assertEquals(DataAvailability.FAILED, v.traffic().availability());
        assertFalse(v.traffic().reason().isBlank());
        // other sections still present
        assertTrue(v.emissions().isAvailable());
        assertNotNull(v.reports());
        assertNotNull(v.security());
    }

    @Test
    void staleDataMarkedStale() {
        InMemoryTwinViewSource twin = new InMemoryTwinViewSource();
        // traffic timestamped long ago
        twin.setTraffic(ViewAvailability.available(DemoTestFixtures.trafficView(T.minusHours(1)), T.minusHours(1)));
        IntegrationViewService svc = service(twin);
        IntegratedView v = svc.snapshot(run(), T);
        assertEquals(DataAvailability.STALE, v.traffic().availability());
        assertNull(v.traffic().value());
    }

    @Test
    void noStageResultInventedWhenSourceEmpty() {
        IntegrationViewService svc = service(new InMemoryTwinViewSource());
        IntegratedView v = svc.snapshot(run(), T);
        assertFalse(v.traffic().isAvailable());
        assertFalse(v.forecast().isAvailable());
        // empty lists for emergency/reports when source empty, not fabricated emergencies
        assertTrue(v.activeEmergencies().isAvailable() && v.activeEmergencies().value().isEmpty());
        assertTrue(v.reports().isAvailable() && v.reports().value().isEmpty());
    }

    @Test
    void warningsPreserved() {
        ScenarioRun run = DemoTestFixtures.scenarioRun("RUN-1", "S", RunStatus.RUNNING).withWarning("w1");
        IntegrationViewService svc = service(new InMemoryTwinViewSource());
        assertTrue(svc.snapshot(run, T).warnings().contains("w1"));
    }
}
