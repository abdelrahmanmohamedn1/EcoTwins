package com.ecotwins.demo.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ViewModelTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void trafficViewValid() {
        SegmentTrafficView s = new SegmentTrafficView("SEG-1", 5, 30.0, 2.0, "FREE_FLOW", false, false, "R1", DataAvailability.AVAILABLE, null);
        TrafficView v = new TrafficView(T, 5, 30.0, 2.0, Map.of("SEG-1", s), true, "SIMULATED");
        assertEquals(5, v.totalVehicles());
    }

    @Test
    void trafficRejectsNegativeAndBlankAndNull() {
        assertThrows(IllegalArgumentException.class, () -> new SegmentTrafficView(" ", 0, 0, 0, "x", false, false, null, DataAvailability.AVAILABLE, null));
        assertThrows(IllegalArgumentException.class, () -> new SegmentTrafficView("S", -1, 0, 0, "x", false, false, null, DataAvailability.AVAILABLE, null));
        assertThrows(IllegalArgumentException.class, () -> new SegmentTrafficView("S", 0, -1, 0, "x", false, false, null, DataAvailability.AVAILABLE, null));
        assertThrows(IllegalArgumentException.class, () -> new TrafficView(T, -1, 0, 0, Map.of(), true, "x"));
        assertThrows(NullPointerException.class, () -> new TrafficView(null, 0, 0, 0, Map.of(), true, "x"));
    }

    @Test
    void emissionValidAndNegativeRejected() {
        SegmentEmissionView s = new SegmentEmissionView("S", 1.0, Duration.ZERO, DataAvailability.AVAILABLE, null);
        EmissionView v = new EmissionView(T, 1.0, Duration.ZERO, Map.of(), Map.of("S", s), true, "SIMULATED_ESTIMATE");
        assertEquals(1.0, v.totalCo2Grams());
        assertThrows(IllegalArgumentException.class, () -> new SegmentEmissionView("S", -1, Duration.ZERO, DataAvailability.AVAILABLE, null));
        assertThrows(IllegalArgumentException.class, () -> new EmissionView(T, -1, Duration.ZERO, Map.of(), Map.of(), true, "x"));
    }

    @Test
    void forecastTimeRangeAndValid() {
        ForecastView v = new ForecastView("F", T, T.plusMinutes(30), "MEDIUM", "ACTIVE", List.of(), true, "SIMULATED");
        assertEquals(T.plusMinutes(30), v.horizonEnd());
        assertThrows(IllegalArgumentException.class, () -> new ForecastView("F", T.plusMinutes(30), T, "m", "s", List.of(), true, "x"));
        assertThrows(IllegalArgumentException.class, () -> new ForecastView(" ", T, T, "m", "s", List.of(), true, "x"));
        assertThrows(IllegalArgumentException.class,
                () -> new PredictedEventView("E", "CONGESTION", "S", T.plusMinutes(1), T, "m", "c", "s"));
    }

    @Test
    void proposalValidAndRange() {
        ProposalView p = new ProposalView("P", 1, "SIGNAL_TIMING", "PROPOSED", List.of(), List.of(), "r", "e", T, T.plusMinutes(1),
                null, null, "BASELINE-FIXED-TIME", Map.of(), Map.of(), false);
        assertEquals("P", p.proposalId());
        assertThrows(IllegalArgumentException.class, () -> new ProposalView("P", -1, "t", "s", List.of(), List.of(), "r", "e", T, T.plusMinutes(1), null, null, null, Map.of(), Map.of(), false));
        assertThrows(IllegalArgumentException.class, () -> new ProposalView("P", 1, "t", "s", List.of(), List.of(), "r", "e", T.plusMinutes(1), T, null, null, null, Map.of(), Map.of(), false));
        assertThrows(UnsupportedOperationException.class, () -> p.affectedSegments().add("x"));
        assertThrows(UnsupportedOperationException.class, () -> p.baselineMetrics().put("x", 1.0));
    }

    @Test
    void commandRequiresIdsAndTimestamp() {
        SignalCommandView c = new SignalCommandView("C", "S", "EXTEND_GREEN", null, Instant.parse("2026-01-01T08:00:00Z"), "PASSED", "APPLIED", null);
        assertEquals("C", c.commandId());
        assertThrows(IllegalArgumentException.class, () -> new SignalCommandView(" ", "S", "t", null, Instant.parse("2026-01-01T08:00:00Z"), "v", "a", null));
        assertThrows(NullPointerException.class, () -> new SignalCommandView("C", "S", "t", null, null, "v", "a", null));
    }

    @Test
    void reportHasNoDescriptionField() {
        ReportView r = new ReportView("R", "SENDER", "INSTITUTIONAL", "S", "HIGH", "ACCEPTED", T, null, null);
        assertEquals("R", r.reportId());
        assertThrows(IllegalArgumentException.class, () -> new ReportView(" ", "S", "t", "S", "h", "s", T, null, null));
        assertThrows(NullPointerException.class, () -> new ReportView("R", "S", "t", "S", "h", "s", null, null, null));
        // no description/payload component exists; JSON must not contain forbidden keys
        String json = r.toString();
        assertFalse(json.toLowerCase().contains("description"));
    }

    @Test
    void activeEmergencyValid() {
        ActiveEmergencyView a = new ActiveEmergencyView("AE", "R", "S", "HIGH", T, "ACTIVE");
        assertEquals("AE", a.activeEmergencyId());
        assertThrows(IllegalArgumentException.class, () -> new ActiveEmergencyView(" ", "R", "S", "H", T, "s"));
    }

    @Test
    void rescueCaseImmutableLists() {
        RescueCaseView rc = new RescueCaseView("AE", "R", "S", "HIGH", "DISPATCHED", "ROUTE", List.of("S"), Duration.ofMinutes(1), T, List.of(), null, null, null, null, null);
        assertThrows(UnsupportedOperationException.class, () -> rc.routeSegments().add("x"));
        assertThrows(UnsupportedOperationException.class, () -> rc.supersededRouteIds().add("x"));
    }

    @Test
    void urgencyValid() {
        UrgencyEntryView e = new UrgencyEntryView(1, "AE", "HIGH", Duration.ofMinutes(1), Duration.ZERO, "severity");
        assertEquals(1, e.rank());
        assertThrows(IllegalArgumentException.class, () -> new UrgencyEntryView(0, "AE", "H", Duration.ZERO, Duration.ZERO, "x"));
        UrgencyOrderView o = new UrgencyOrderView(T, List.of(e), DataAvailability.AVAILABLE, null);
        assertEquals(1, o.entries().size());
        assertThrows(UnsupportedOperationException.class, () -> o.entries().add(e));
    }

    @Test
    void securityEventAndStatusValid() {
        SecurityEventView ev = new SecurityEventView("E", com.ecotwins.demo.security.SecurityEventType.SENDER_AUTHENTICATION,
                Instant.parse("2026-01-01T08:00:00Z"), T, "A", "S", com.ecotwins.demo.security.VerificationOutcome.PASSED, null, false);
        SecurityStatusView s = new SecurityStatusView(T, List.of(ev), Map.of(), 0, 0, DataAvailability.AVAILABLE, null);
        assertEquals(1, s.events().size());
        assertThrows(UnsupportedOperationException.class, () -> s.events().add(ev));
    }

    @Test
    void integratedViewImmutableWarnings() {
        IntegratedView v = new IntegratedView("R", "S", RunStatus.RUNNING, T,
                ViewAvailability.unavailable("x", T), ViewAvailability.unavailable("x", T), ViewAvailability.unavailable("x", T),
                ViewAvailability.unavailable("x", T), ViewAvailability.unavailable("x", T), ViewAvailability.unavailable("x", T),
                ViewAvailability.unavailable("x", T), ViewAvailability.unavailable("x", T), ViewAvailability.unavailable("x", T),
                ViewAvailability.unavailable("x", T), ViewAvailability.unavailable("x", T), List.of("w"));
        assertEquals(List.of("w"), v.warnings());
        assertThrows(UnsupportedOperationException.class, () -> v.warnings().add("x"));
    }
}
