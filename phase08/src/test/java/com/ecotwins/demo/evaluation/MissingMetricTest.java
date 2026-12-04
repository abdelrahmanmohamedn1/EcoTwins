package com.ecotwins.demo.evaluation;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MissingMetricTest {

    private final BaselineComparisonBuilder b = new BaselineComparisonBuilder();

    @Test
    void absentBaselineOrScenarioUnavailableNeverZeroFilled() {
        var metrics = b.compareAll(Map.of(), Map.of(), 1e-9);
        assertFalse(metrics.isEmpty());
        for (MetricComparison m : metrics) {
            assertEquals(MetricAvailability.UNAVAILABLE, m.availability());
            assertNull(m.baselineValue());
            assertNull(m.scenarioValue());
            assertNull(m.delta());
            assertNotNull(m.unavailableReason());
            // never zero-filled
            assertNotEquals(0.0, m.scenarioValue());
        }
    }
}
