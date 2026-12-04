package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.EmissionView;
import com.ecotwins.demo.model.SegmentEmissionView;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EmissionViewBuilderTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void classTotalsSegmentTotalsIdleEstimateLabelTotalConsistency() {
        EmissionViewBuilder b = new EmissionViewBuilder();
        EmissionView v = b.build(T, List.of(
                new SegmentEmissionView("SEG-1", 100.0, Duration.ofMinutes(1), DataAvailability.AVAILABLE, null),
                new SegmentEmissionView("SEG-2", 200.0, Duration.ofMinutes(2), DataAvailability.AVAILABLE, null)),
                Map.of("CAR", 250.0, "BUS", 50.0), true, null);
        assertEquals(300.0, v.totalCo2Grams(), 1e-9);
        assertEquals(Duration.ofMinutes(3), v.totalIdleDuration());
        assertEquals(2, v.bySegment().size());
        assertEquals(300.0, v.co2ByVehicleClass().values().stream().mapToDouble(Double::doubleValue).sum(), 1e-9);
        assertEquals("SIMULATED_ESTIMATE", v.label());
        assertTrue(v.estimated());
        // total consistent with segment sum
        double segSum = v.bySegment().values().stream().mapToDouble(SegmentEmissionView::co2Grams).sum();
        assertEquals(segSum, v.totalCo2Grams(), 1e-9);
    }
}
