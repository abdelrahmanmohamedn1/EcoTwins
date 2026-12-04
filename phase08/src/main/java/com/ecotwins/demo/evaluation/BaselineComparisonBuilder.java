package com.ecotwins.demo.evaluation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Builds comparisons for the union of metric keys; preserves original display
 * metadata; computes overall conclusion. Missing metrics UNAVAILABLE.
 */
public final class BaselineComparisonBuilder {

    private final EvaluationMetricCalculator calculator = new EvaluationMetricCalculator();

    public List<MetricComparison> compareAll(Map<String, EvaluationMetricValue> baseline,
                                             Map<String, EvaluationMetricValue> scenario,
                                             double epsilon) {
        Map<String, EvaluationMetricValue> b = baseline == null ? Map.of() : baseline;
        Map<String, EvaluationMetricValue> s = scenario == null ? Map.of() : scenario;
        TreeSet<String> keys = new TreeSet<>();
        keys.addAll(b.keySet());
        keys.addAll(s.keySet());
        // include the six known keys so missing ones are reported UNAVAILABLE
        keys.addAll(EvaluationMetricKeys.keys());

        List<MetricComparison> out = new ArrayList<>();
        for (String key : keys) {
            EvaluationMetricValue bv = b.get(key);
            EvaluationMetricValue sv = s.get(key);
            if (bv == null && sv == null) {
                // known key with no data -> UNAVAILABLE, never zero-filled
                ImprovementDirection dir = EvaluationMetricKeys.direction(key);
                out.add(new MetricComparison(key, EvaluationMetricKeys.displayName(key), EvaluationMetricKeys.unit(key),
                        MetricAvailability.UNAVAILABLE, "no baseline or scenario value", null, null, null, dir,
                        ComparisonOutcome.UNAVAILABLE, ""));
            } else {
                out.add(calculator.compare(bv, sv, epsilon));
            }
        }
        return out;
    }

    public EvaluationConclusion conclusion(List<MetricComparison> metrics) {
        int available = 0;
        int improved = 0;
        int regression = 0;
        for (MetricComparison m : metrics) {
            if (m.availability() == MetricAvailability.AVAILABLE) {
                available++;
                if (m.outcome() == ComparisonOutcome.IMPROVED) {
                    improved++;
                } else if (m.outcome() == ComparisonOutcome.REGRESSION) {
                    regression++;
                }
            }
        }
        if (available == 0) {
            return EvaluationConclusion.UNAVAILABLE;
        }
        if (improved > 0 && regression > 0) {
            return EvaluationConclusion.MIXED;
        }
        if (regression > 0) {
            return EvaluationConclusion.REGRESSION;
        }
        if (improved > 0) {
            return EvaluationConclusion.IMPROVED;
        }
        return EvaluationConclusion.NO_IMPROVEMENT;
    }
}
