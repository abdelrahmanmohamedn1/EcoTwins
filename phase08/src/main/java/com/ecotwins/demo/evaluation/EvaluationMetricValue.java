package com.ecotwins.demo.evaluation;

import java.util.Objects;

/**
 * One measured metric value.
 *
 * @param metricKey         nonblank metric key
 * @param displayName       display name
 * @param unit              unit
 * @param value             numeric value
 * @param calculationMethod calculation method description
 * @param direction         improvement direction
 */
public record EvaluationMetricValue(
        String metricKey,
        String displayName,
        String unit,
        double value,
        String calculationMethod,
        ImprovementDirection direction) {

    public EvaluationMetricValue {
        Objects.requireNonNull(metricKey, "metricKey must not be null");
        if (metricKey.isBlank()) {
            throw new IllegalArgumentException("metricKey must be nonblank");
        }
        Objects.requireNonNull(direction, "direction must not be null");
        if (Double.isNaN(value)) {
            throw new IllegalArgumentException("value must not be NaN");
        }
    }
}
