package com.ecotwins.demo.evaluation;

import java.util.List;
import java.util.Optional;

/**
 * The six evaluation metric keys with exact display names, units and directions.
 */
public final class EvaluationMetricKeys {

    public static final String AVERAGE_SPEED_KPH = "average_speed_kph";
    public static final String CONGESTION_SEVERITY = "congestion_severity";
    public static final String IDLE_CO2_GRAMS = "idle_co2_grams";
    public static final String RESCUE_TIME_SECONDS = "rescue_time_seconds";
    public static final String RESOLVED_EMERGENCIES = "resolved_emergencies";
    public static final String SIGNAL_DELAY_SECONDS = "signal_delay_seconds";

    /** Metadata for one metric key. */
    public record MetricMeta(String key, String displayName, String unit, ImprovementDirection direction) {
    }

    private static final List<MetricMeta> ALL = List.of(
            new MetricMeta(AVERAGE_SPEED_KPH, "Average Speed", "km/h", ImprovementDirection.HIGHER_IS_BETTER),
            new MetricMeta(CONGESTION_SEVERITY, "Congestion Severity", "index", ImprovementDirection.LOWER_IS_BETTER),
            new MetricMeta(IDLE_CO2_GRAMS, "Idle CO2", "g", ImprovementDirection.LOWER_IS_BETTER),
            new MetricMeta(RESCUE_TIME_SECONDS, "Rescue Time", "s", ImprovementDirection.LOWER_IS_BETTER),
            new MetricMeta(RESOLVED_EMERGENCIES, "Resolved Emergencies", "count", ImprovementDirection.HIGHER_IS_BETTER),
            new MetricMeta(SIGNAL_DELAY_SECONDS, "Signal Delay", "s", ImprovementDirection.LOWER_IS_BETTER));

    public static List<MetricMeta> all() {
        return ALL;
    }

    public static List<String> keys() {
        return ALL.stream().map(MetricMeta::key).toList();
    }

    public static Optional<MetricMeta> meta(String key) {
        return ALL.stream().filter(m -> m.key().equals(key)).findFirst();
    }

    public static String displayName(String key) {
        return meta(key).map(MetricMeta::displayName).orElse(key);
    }

    public static String unit(String key) {
        return meta(key).map(MetricMeta::unit).orElse("");
    }

    public static ImprovementDirection direction(String key) {
        return meta(key).map(MetricMeta::direction).orElse(ImprovementDirection.HIGHER_IS_BETTER);
    }

    private EvaluationMetricKeys() {
    }
}
