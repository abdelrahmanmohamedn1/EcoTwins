package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.TrafficView;
import com.ecotwins.demo.model.ViewAvailability;
import com.ecotwins.demo.source.InMemoryTwinViewSource;
import com.ecotwins.demo.source.InMemoryForecastViewSource;
import com.ecotwins.demo.source.InMemoryControlViewSource;
import com.ecotwins.demo.source.InMemoryEmergencyViewSource;
import com.ecotwins.demo.source.InMemoryRescueViewSource;
import com.ecotwins.demo.source.InMemorySecurityViewSource;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.model.*;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TrafficAvailabilityTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    private IntegratedView build(InMemoryTwinViewSource twin, LocalDateTime now) {
        IntegrationViewService svc = new IntegrationViewService(twin, new InMemoryForecastViewSource(), new InMemoryControlViewSource(),
                new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(), new InMemorySecurityViewSource(), null);
        return svc.snapshot(DemoTestFixtures.scenarioRun("R", "S", RunStatus.RUNNING), now);
    }

    @Test
    void staleInvalidUnavailableFailedLabelledNotReplacedByLastKnown() {
        // unavailable
        assertEquals(DataAvailability.UNAVAILABLE, build(new InMemoryTwinViewSource(), T).traffic().availability());

        // invalid
        InMemoryTwinViewSource invalid = new InMemoryTwinViewSource();
        invalid.setTraffic(ViewAvailability.invalid("bad reading", T));
        assertEquals(DataAvailability.INVALID, build(invalid, T).traffic().availability());

        // failed
        InMemoryTwinViewSource failed = new InMemoryTwinViewSource();
        failed.setTraffic(ViewAvailability.failed("source error", T));
        assertEquals(DataAvailability.FAILED, build(failed, T).traffic().availability());

        // stale
        InMemoryTwinViewSource stale = new InMemoryTwinViewSource();
        stale.setTraffic(ViewAvailability.available(DemoTestFixtures.trafficView(T.minusHours(1)), T.minusHours(1)));
        IntegratedView v = build(stale, T);
        assertEquals(DataAvailability.STALE, v.traffic().availability());
        assertNull(v.traffic().value()); // not last-known current
    }
}
