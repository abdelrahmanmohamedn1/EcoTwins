package com.ecotwins.demo.evaluation;

/**
 * Exact baseline-vs-scenario comparison with direction rules and epsilon.
 * Missing baseline or scenario -> UNAVAILABLE (never zero-filled).
 */
public final class EvaluationMetricCalculator {

    public MetricComparison compare(EvaluationMetricValue baseline, EvaluationMetricValue scenario, double epsilon) {
        String key = scenario != null ? scenario.metricKey() : (baseline != null ? baseline.metricKey() : null);
        String displayName = scenario != null ? scenario.displayName()
                : (baseline != null ? baseline.displayName() : EvaluationMetricKeys.displayName(key));
        String unit = scenario != null ? scenario.unit() : (baseline != null ? baseline.unit() : EvaluationMetricKeys.unit(key));
        ImprovementDirection direction = scenario != null ? scenario.direction()
                : (baseline != null ? baseline.direction() : EvaluationMetricKeys.direction(key));
        String method = scenario != null ? scenario.calculationMethod()
                : (baseline != null ? baseline.calculationMethod() : "");

        if (key == null) {
            throw new IllegalArgumentException("metric key required");
        }
        if (baseline == null || scenario == null) {
            String reason = baseline == null && scenario == null ? "no baseline or scenario value"
                    : baseline == null ? "no baseline value" : "no scenario value";
            return new MetricComparison(key, displayName, unit, MetricAvailability.UNAVAILABLE, reason,
                    null, null, null, direction, ComparisonOutcome.UNAVAILABLE, method);
        }

        double baselineValue = baseline.value();
        double scenarioValue = scenario.value();
        double delta = scenarioValue - baselineValue;
        ComparisonOutcome outcome = classify(delta, direction, epsilon);

        return new MetricComparison(key, displayName, unit, MetricAvailability.AVAILABLE, null,
                baselineValue, scenarioValue, delta, direction, outcome, method);
    }

    /** Classify delta. Strictly beyond epsilon counts; exact epsilon boundary is NO_IMPROVEMENT. */
    public ComparisonOutcome classify(double delta, ImprovementDirection direction, double epsilon) {
        if (direction == ImprovementDirection.HIGHER_IS_BETTER) {
            if (delta > epsilon) {
                return ComparisonOutcome.IMPROVED;
            }
            if (delta < -epsilon) {
                return ComparisonOutcome.REGRESSION;
            }
            return ComparisonOutcome.NO_IMPROVEMENT;
        } else {
            if (delta < -epsilon) {
                return ComparisonOutcome.IMPROVED;
            }
            if (delta > epsilon) {
                return ComparisonOutcome.REGRESSION;
            }
            return ComparisonOutcome.NO_IMPROVEMENT;
        }
    }
}
