package com.ecotwins.demo.evaluation;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BaselineComparisonTest {

    private final BaselineComparisonBuilder b = new BaselineComparisonBuilder();

    private EvaluationMetricValue v(String key, double value, ImprovementDirection dir) {
        return new EvaluationMetricValue(key, key, "u", value, "m", dir);
    }

    @Test
    void realImprovementNoImprovementRegressionPerDirection() {
        // higher-is-better improved
        var metrics = b.compareAll(Map.of("average_speed_kph", v("average_speed_kph", 40, ImprovementDirection.HIGHER_IS_BETTER)),
                Map.of("average_speed_kph", v("average_speed_kph", 50, ImprovementDirection.HIGHER_IS_BETTER)), 1e-9);
        var speed = metrics.stream().filter(m -> m.metricKey().equals("average_speed_kph")).findFirst().orElseThrow();
        assertEquals(ComparisonOutcome.IMPROVED, speed.outcome());

        // lower-is-better regression
        var metrics2 = b.compareAll(Map.of("idle_co2_grams", v("idle_co2_grams", 100, ImprovementDirection.LOWER_IS_BETTER)),
                Map.of("idle_co2_grams", v("idle_co2_grams", 200, ImprovementDirection.LOWER_IS_BETTER)), 1e-9);
        var co2 = metrics2.stream().filter(m -> m.metricKey().equals("idle_co2_grams")).findFirst().orElseThrow();
        assertEquals(ComparisonOutcome.REGRESSION, co2.outcome());
    }

    @Test
    void unionOfKeysPreserveMetadata() {
        var metrics = b.compareAll(Map.of("x", v("x", 1, ImprovementDirection.HIGHER_IS_BETTER)), Map.of("y", v("y", 2, ImprovementDirection.LOWER_IS_BETTER)), 1e-9);
        assertTrue(metrics.stream().anyMatch(m -> m.metricKey().equals("x")));
        assertTrue(metrics.stream().anyMatch(m -> m.metricKey().equals("y")));
        // six known keys present as UNAVAILABLE if missing
        assertTrue(metrics.stream().anyMatch(m -> m.metricKey().equals("average_speed_kph")));
    }

    @Test
    void conclusion() {
        assertEquals(EvaluationConclusion.IMPROVED, b.conclusion(List.of(
                cmp(ComparisonOutcome.IMPROVED, MetricAvailability.AVAILABLE))));
        assertEquals(EvaluationConclusion.REGRESSION, b.conclusion(List.of(cmp(ComparisonOutcome.REGRESSION, MetricAvailability.AVAILABLE))));
        assertEquals(EvaluationConclusion.NO_IMPROVEMENT, b.conclusion(List.of(cmp(ComparisonOutcome.NO_IMPROVEMENT, MetricAvailability.AVAILABLE))));
        assertEquals(EvaluationConclusion.MIXED, b.conclusion(List.of(cmp(ComparisonOutcome.IMPROVED, MetricAvailability.AVAILABLE), cmp(ComparisonOutcome.REGRESSION, MetricAvailability.AVAILABLE))));
        assertEquals(EvaluationConclusion.UNAVAILABLE, b.conclusion(List.of(cmp(ComparisonOutcome.UNAVAILABLE, MetricAvailability.UNAVAILABLE))));
    }

    private MetricComparison cmp(ComparisonOutcome o, MetricAvailability a) {
        return new MetricComparison("k", "k", "u", a, null, 1.0, 1.0, 0.0, ImprovementDirection.HIGHER_IS_BETTER, o, "m");
    }
}
