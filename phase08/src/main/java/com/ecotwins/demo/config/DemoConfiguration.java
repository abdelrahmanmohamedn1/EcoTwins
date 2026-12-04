package com.ecotwins.demo.config;

import com.ecotwins.demo.error.DemoConfigurationException;

import java.time.Duration;
import java.util.Objects;

/**
 * Phase 08 configuration.
 *
 * @param baselinePlanId         nonblank baseline plan id
 * @param viewStaleAfter         positive staleness threshold
 * @param evaluationMaxDuration  positive maximum evaluation range
 * @param httpPort               positive HTTP port
 */
public record DemoConfiguration(
        String baselinePlanId,
        Duration viewStaleAfter,
        Duration evaluationMaxDuration,
        int httpPort) {

    public DemoConfiguration {
        Objects.requireNonNull(baselinePlanId, "baselinePlanId must not be null");
        if (baselinePlanId.isBlank()) {
            throw new DemoConfigurationException("baselinePlanId must be nonblank");
        }
        requirePositive(viewStaleAfter, "viewStaleAfter");
        requirePositive(evaluationMaxDuration, "evaluationMaxDuration");
        if (httpPort <= 0) {
            throw new DemoConfigurationException("httpPort must be positive");
        }
    }

    public static DemoConfiguration defaults() {
        return new DemoConfiguration(
                DemoDefaults.BASELINE_PLAN_ID,
                DemoDefaults.VIEW_STALE_AFTER,
                DemoDefaults.EVALUATION_MAX_DURATION,
                DemoDefaults.HTTP_PORT);
    }

    private static void requirePositive(Duration d, String name) {
        Objects.requireNonNull(d, name + " must not be null");
        if (d.isZero() || d.isNegative()) {
            throw new DemoConfigurationException(name + " must be positive");
        }
    }
}
