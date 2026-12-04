package com.ecotwins.demo.source;

import com.ecotwins.demo.evaluation.EvaluationMetricValue;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

/** Baseline metric source. Empty optional = no supported baseline (never fabricated). */
public interface BaselineMetricSource {

    Optional<Map<String, EvaluationMetricValue>> baselineMetrics(String baselinePlanId, LocalDateTime from, LocalDateTime to);
}
