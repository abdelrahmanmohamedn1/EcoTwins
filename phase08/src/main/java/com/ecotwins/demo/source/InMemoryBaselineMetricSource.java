package com.ecotwins.demo.source;

import com.ecotwins.demo.evaluation.EvaluationMetricValue;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Mutable in-memory {@link BaselineMetricSource}; returns immutable maps. */
public final class InMemoryBaselineMetricSource implements BaselineMetricSource {

    private final Map<String, EvaluationMetricValue> baseline = new LinkedHashMap<>();
    private boolean supported = true;

    public void setBaseline(Map<String, EvaluationMetricValue> metrics) {
        baseline.clear();
        baseline.putAll(metrics);
    }

    public void setSupported(boolean supported) {
        this.supported = supported;
    }

    @Override
    public Optional<Map<String, EvaluationMetricValue>> baselineMetrics(String baselinePlanId, LocalDateTime from, LocalDateTime to) {
        if (!supported) {
            return Optional.empty();
        }
        return Optional.of(Collections.unmodifiableMap(new LinkedHashMap<>(baseline)));
    }
}
