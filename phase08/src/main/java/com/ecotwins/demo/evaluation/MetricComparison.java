package com.ecotwins.demo.evaluation;

/**
 * Baseline-vs-scenario comparison for one metric.
 *
 * @param metricKey          nonblank key
 * @param displayName        display name
 * @param unit               unit
 * @param availability       availability
 * @param unavailableReason  reason when unavailable (nullable)
 * @param baselineValue      baseline value (nullable when unavailable)
 * @param scenarioValue      scenario value (nullable when unavailable)
 * @param delta              scenario - baseline (nullable when unavailable)
 * @param direction          improvement direction
 * @param outcome            comparison outcome
 * @param calculationMethod  calculation method
 */
public record MetricComparison(
        String metricKey,
        String displayName,
        String unit,
        MetricAvailability availability,
        String unavailableReason,
        Double baselineValue,
        Double scenarioValue,
        Double delta,
        ImprovementDirection direction,
        ComparisonOutcome outcome,
        String calculationMethod) {

    public MetricComparison {
        if (metricKey == null || metricKey.isBlank()) {
            throw new IllegalArgumentException("metricKey must be nonblank");
        }
        if (availability == MetricAvailability.UNAVAILABLE) {
            baselineValue = null;
            scenarioValue = null;
            delta = null;
            outcome = ComparisonOutcome.UNAVAILABLE;
        }
    }
}
