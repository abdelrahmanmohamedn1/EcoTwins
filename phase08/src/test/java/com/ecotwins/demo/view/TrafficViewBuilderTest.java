package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.SegmentTrafficView;
import com.ecotwins.demo.model.TrafficView;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TrafficViewBuilderTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    private SegmentTrafficView seg(String id, int vehicles, double speed, double density, String congestion, boolean blocked, boolean stale) {
        return new SegmentTrafficView(id, vehicles, speed, density, congestion, blocked, stale, "R-" + id, DataAvailability.AVAILABLE, null);
    }

    @Test
    void segmentValuesTotalsWeightedSpeedCongestionBlockedStaleLabel() {
        TrafficViewBuilder b = new TrafficViewBuilder();
        TrafficView v = b.build(T, List.of(
                seg("SEG-2", 5, 50.0, 3.0, "MODERATE", false, false),
                seg("SEG-1", 10, 40.0, 5.0, "FREE_FLOW", true, true)), true, "SIMULATED");
        // deterministic order
        assertEquals(List.of("SEG-1", "SEG-2"), v.segments().keySet().stream().toList());
        assertEquals(15, v.totalVehicles());
        // weighted speed = (40*10 + 50*5)/15 = 43.33
        assertEquals(43.333333, v.averageSpeedKph(), 1e-4);
        assertTrue(v.segments().get("SEG-1").blocked());
        assertTrue(v.segments().get("SEG-1").stale());
        assertEquals("SIMULATED", v.label());
        assertTrue(v.simulated());
    }

    @Test
    void noMutationOfInput() {
        SegmentTrafficView s = seg("SEG-1", 1, 1, 1, "x", false, false);
        List<SegmentTrafficView> in = new java.util.ArrayList<>(List.of(s));
        new TrafficViewBuilder().build(T, in, true, null);
        assertEquals(1, in.size());
    }
}
