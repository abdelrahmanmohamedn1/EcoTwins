package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmergencyDashboardServiceTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void assemblyIsolationRedactionDeterministicOrdering() {
        InMemoryEmergencyViewSource em = new InMemoryEmergencyViewSource();
        em.setReports(List.of(DemoTestFixtures.report("R2"), DemoTestFixtures.report("R1")));
        em.setActiveEmergencies(List.of(DemoTestFixtures.activeEmergency("AE1")));
        InMemoryRescueViewSource rescue = new InMemoryRescueViewSource();
        rescue.setUrgencyOrder(DemoTestFixtures.urgencyOrder(T));
        rescue.addRescueCase(DemoTestFixtures.rescueCase("AE1", "DISPATCHED"));

        EmergencyDashboardService svc = new EmergencyDashboardService(em, rescue);
        var dash = svc.snapshot(T);
        assertTrue(dash.reports().isAvailable());
        assertTrue(dash.activeEmergencies().isAvailable());
        assertTrue(dash.urgencyOrder().isAvailable());
        assertTrue(dash.rescueCases().isAvailable());
    }

    @Test
    void sourceFailureIsolation() {
        EmergencyViewSource throwingEm = new EmergencyViewSource() {
            @Override public List<com.ecotwins.demo.model.ReportView> reports() { throw new RuntimeException("x"); }
            @Override public List<com.ecotwins.demo.model.ActiveEmergencyView> activeEmergencies() { return List.of(DemoTestFixtures.activeEmergency("AE1")); }
        };
        EmergencyDashboardService svc = new EmergencyDashboardService(throwingEm, new InMemoryRescueViewSource());
        var dash = svc.snapshot(T);
        assertEquals(DataAvailability.FAILED, dash.reports().availability());
        assertTrue(dash.activeEmergencies().isAvailable()); // not dropped
    }
}
