package com.ecotwins.demo.evaluation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EvaluationMetricCalculatorTest {

    private final EvaluationMetricCalculator calc = new EvaluationMetricCalculator();

    private EvaluationMetricValue v(String key, double value, ImprovementDirection dir) {
        return new EvaluationMetricValue(key, key, "u", value, "m", dir);
    }

    @Test
    void higherIsBetter() {
        assertEquals(ComparisonOutcome.IMPROVED, calc.compare(v("average_speed_kph", 40, ImprovementDirection.HIGHER_IS_BETTER), v("average_speed_kph", 50, ImprovementDirection.HIGHER_IS_BETTER), 1e-9).outcome());
        assertEquals(ComparisonOutcome.REGRESSION, calc.compare(v("average_speed_kph", 50, ImprovementDirection.HIGHER_IS_BETTER), v("average_speed_kph", 40, ImprovementDirection.HIGHER_IS_BETTER), 1e-9).outcome());
    }

    @Test
    void lowerIsBetter() {
        assertEquals(ComparisonOutcome.IMPROVED, calc.compare(v("idle_co2_grams", 100, ImprovementDirection.LOWER_IS_BETTER), v("idle_co2_grams", 80, ImprovementDirection.LOWER_IS_BETTER), 1e-9).outcome());
        assertEquals(ComparisonOutcome.REGRESSION, calc.compare(v("idle_co2_grams", 80, ImprovementDirection.LOWER_IS_BETTER), v("idle_co2_grams", 100, ImprovementDirection.LOWER_IS_BETTER), 1e-9).outcome());
    }

    @Test
    void positiveNegativeDelta() {
        MetricComparison pos = calc.compare(v("m", 10, ImprovementDirection.HIGHER_IS_BETTER), v("m", 12, ImprovementDirection.HIGHER_IS_BETTER), 1e-9);
        assertEquals(2.0, pos.delta(), 1e-9);
        MetricComparison neg = calc.compare(v("m", 12, ImprovementDirection.HIGHER_IS_BETTER), v("m", 10, ImprovementDirection.HIGHER_IS_BETTER), 1e-9);
        assertEquals(-2.0, neg.delta(), 1e-9);
    }

    @Test
    void exactEpsilonBoundary() {
        double eps = 1e-9;
        // delta == epsilon exactly -> NO_IMPROVEMENT (strictly beyond required)
        assertEquals(ComparisonOutcome.NO_IMPROVEMENT, calc.compare(v("m", 0, ImprovementDirection.HIGHER_IS_BETTER), v("m", eps, ImprovementDirection.HIGHER_IS_BETTER), eps).outcome());
        assertEquals(ComparisonOutcome.NO_IMPROVEMENT, calc.compare(v("m", 0, ImprovementDirection.HIGHER_IS_BETTER), v("m", -eps, ImprovementDirection.HIGHER_IS_BETTER), eps).outcome());
        // just beyond
        assertEquals(ComparisonOutcome.IMPROVED, calc.compare(v("m", 0, ImprovementDirection.HIGHER_IS_BETTER), v("m", eps * 2, ImprovementDirection.HIGHER_IS_BETTER), eps).outcome());
    }

    @Test
    void noImprovement() {
        assertEquals(ComparisonOutcome.NO_IMPROVEMENT, calc.compare(v("m", 5, ImprovementDirection.HIGHER_IS_BETTER), v("m", 5, ImprovementDirection.HIGHER_IS_BETTER), 1e-9).outcome());
    }

    @Test
    void unavailableInput() {
        MetricComparison c = calc.compare(null, v("m", 1, ImprovementDirection.HIGHER_IS_BETTER), 1e-9);
        assertEquals(MetricAvailability.UNAVAILABLE, c.availability());
        assertEquals(ComparisonOutcome.UNAVAILABLE, c.outcome());
        assertNull(c.baselineValue());
        assertNotNull(c.unavailableReason());
    }
}
