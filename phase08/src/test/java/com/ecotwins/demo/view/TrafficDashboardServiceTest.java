package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.ViewAvailability;
import com.ecotwins.demo.model.TrafficView;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TrafficDashboardServiceTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void sectionAssemblyIsolationOrderingNoCrossMutation() {
        InMemoryTwinViewSource twin = new InMemoryTwinViewSource();
        twin.setTrafficAvailable(DemoTestFixtures.trafficView(T));
        twin.setEmissionsAvailable(DemoTestFixtures.emissionView(T));
        InMemoryForecastViewSource fc = new InMemoryForecastViewSource();
        fc.setForecastAvailable(DemoTestFixtures.forecastView(T));
        InMemoryControlViewSource control = new InMemoryControlViewSource();
        control.addProposal(DemoTestFixtures.proposal("P1"));
        // control throws on commands
        ControlViewSource throwingControl = new ControlViewSource() {
            @Override public java.util.List<com.ecotwins.demo.model.ProposalView> proposals() { return control.proposals(); }
            @Override public java.util.List<com.ecotwins.demo.model.SignalCommandView> commands() { throw new RuntimeException("boom"); }
            @Override public LocalDateTime currentSimulatedTime() { return T; }
        };

        TrafficDashboardService svc = new TrafficDashboardService(twin, fc, throwingControl);
        var dash = svc.snapshot(T);

        assertTrue(dash.traffic().isAvailable());
        assertTrue(dash.emissions().isAvailable());
        assertTrue(dash.forecast().isAvailable());
        assertTrue(dash.proposals().isAvailable());
        assertEquals(DataAvailability.FAILED, dash.commands().availability()); // isolated
        // no cross-section mutation
        assertEquals(1, dash.proposals().value().size());
    }

    @Test
    void sourceFailureIsolationForTwin() {
        TwinViewSource throwing = new TwinViewSource() {
            @Override public ViewAvailability<TrafficView> trafficView(LocalDateTime n) { throw new RuntimeException("x"); }
            @Override public ViewAvailability<com.ecotwins.demo.model.EmissionView> emissionView(LocalDateTime n) { return ViewAvailability.unavailable("none", n); }
            @Override public LocalDateTime currentSimulatedTime() { return T; }
        };
        TrafficDashboardService svc = new TrafficDashboardService(throwing, new InMemoryForecastViewSource(), new InMemoryControlViewSource());
        var dash = svc.snapshot(T);
        assertEquals(DataAvailability.FAILED, dash.traffic().availability());
        assertNotNull(dash.forecast()); // other sections intact
    }
}
