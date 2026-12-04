package com.ecotwins.demo.source;

import com.ecotwins.demo.evaluation.EvaluationMetricValue;
import com.ecotwins.demo.model.ScenarioRun;

import java.time.LocalDateTime;
import java.util.Map;

/** Scenario metric source. Unsupported metrics are omitted, never zero-filled. */
public interface ScenarioMetricSource {

    Map<String, EvaluationMetricValue> scenarioMetrics(ScenarioRun run, LocalDateTime from, LocalDateTime to);
}
