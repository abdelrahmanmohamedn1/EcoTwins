package com.ecotwins.demo.config;

import java.time.Duration;

/** Fixed Phase 08 defaults (see phase08/task "Scenario defaults"). */
public final class DemoDefaults {

    /** HTTP port for the read-only dashboard server. */
    public static final int HTTP_PORT = 8091;
    /** Data older than this relative to the caller-supplied simulated time is marked stale. */
    public static final Duration VIEW_STALE_AFTER = Duration.ofMinutes(5);
    /** Maximum evaluation time range. */
    public static final Duration EVALUATION_MAX_DURATION = Duration.ofHours(24);
    /** Default forecast horizon. */
    public static final Duration DEFAULT_FORECAST_HORIZON = Duration.ofMinutes(30);
    /** Label applied to simulated data. */
    public static final String SIMULATED_LABEL = "SIMULATED";
    /** Label applied to estimated (non-measured) data. */
    public static final String ESTIMATE_LABEL = "SIMULATED_ESTIMATE";
    /** Epsilon for improvement/regression classification. */
    public static final double IMPROVEMENT_EPSILON = 1e-9;
    /** Baseline signal plan id (fixed-timing plan without ambulance priority). */
    public static final String BASELINE_PLAN_ID = "BASELINE-FIXED-TIME";
    /** Default evaluation scenario id. */
    public static final String DEFAULT_SCENARIO_ID = "SCN-EVALUATION";

    private DemoDefaults() {
    }
}
