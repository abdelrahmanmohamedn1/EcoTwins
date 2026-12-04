package com.ecotwins.demo.source;

import com.ecotwins.demo.evaluation.EvaluationMetricValue;
import com.ecotwins.demo.model.ScenarioRun;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Mutable in-memory {@link ScenarioMetricSource}; returns immutable maps. */
public final class InMemoryScenarioMetricSource implements ScenarioMetricSource {

    private final Map<String, EvaluationMetricValue> metrics = new LinkedHashMap<>();

    public void setMetrics(Map<String, EvaluationMetricValue> metrics) {
        this.metrics.clear();
        this.metrics.putAll(metrics);
    }

    public void setMetric(String key, EvaluationMetricValue value) {
        this.metrics.put(key, value);
    }

    @Override
    public Map<String, EvaluationMetricValue> scenarioMetrics(ScenarioRun run, LocalDateTime from, LocalDateTime to) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(metrics));
    }
}
