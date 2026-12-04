package com.ecotwins.demo.integration;

import com.ecotwins.demo.evaluation.EvaluationMetricKeys;
import com.ecotwins.demo.evaluation.EvaluationMetricValue;
import com.ecotwins.demo.evaluation.ImprovementDirection;
import com.ecotwins.demo.model.RescueCaseView;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.model.TrafficView;
import com.ecotwins.demo.model.EmissionView;
import com.ecotwins.demo.model.ViewAvailability;
import com.ecotwins.demo.source.ControlViewSource;
import com.ecotwins.demo.source.EmergencyViewSource;
import com.ecotwins.demo.source.RescueViewSource;
import com.ecotwins.demo.source.ScenarioMetricSource;
import com.ecotwins.demo.source.TwinViewSource;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Derives scenario metrics from traffic, emissions, control and rescue views
 * where available; omits unsupported metrics (never zero-fills). Adapts only
 * inside integration; uses Phase-08 source ports (backed by prior-phase adapters
 * in production).
 */
public final class PriorPhaseScenarioMetricAdapter implements ScenarioMetricSource {

    private final TwinViewSource twin;
    private final ControlViewSource control;
    private final EmergencyViewSource emergency;
    private final RescueViewSource rescue;

    public PriorPhaseScenarioMetricAdapter(TwinViewSource twin, ControlViewSource control,
                                           EmergencyViewSource emergency, RescueViewSource rescue) {
        this.twin = twin;
        this.control = control;
        this.emergency = emergency;
        this.rescue = rescue;
    }

    @Override
    public Map<String, EvaluationMetricValue> scenarioMetrics(ScenarioRun run, LocalDateTime from, LocalDateTime to) {
        Map<String, EvaluationMetricValue> out = new HashMap<>();

        // average_speed_kph from traffic at `to`
        try {
            if (twin != null) {
                ViewAvailability<TrafficView> tv = twin.trafficView(to);
                if (tv != null && tv.isAvailable()) {
                    out.put(EvaluationMetricKeys.AVERAGE_SPEED_KPH, metric(
                            EvaluationMetricKeys.AVERAGE_SPEED_KPH, tv.value().averageSpeedKph(),
                            "average of segment speeds at horizon", ImprovementDirection.HIGHER_IS_BETTER));
                }
                ViewAvailability<EmissionView> ev = twin.emissionView(to);
                if (ev != null && ev.isAvailable()) {
                    out.put(EvaluationMetricKeys.IDLE_CO2_GRAMS, metric(
                            EvaluationMetricKeys.IDLE_CO2_GRAMS, ev.value().totalCo2Grams(),
                            "total idle CO2 grams", ImprovementDirection.LOWER_IS_BETTER));
                }
            }
        } catch (RuntimeException ignored) {
        }

        // rescue metrics from rescue views
        try {
            if (rescue != null) {
                java.util.List<RescueCaseView> cases = rescue.rescueCases();
                long resolved = 0;
                long total = 0;
                double rescueSecondsSum = 0.0;
                long rescueCount = 0;
                for (RescueCaseView c : cases) {
                    total++;
                    String state = c.state() == null ? "" : c.state().toUpperCase(Locale.ROOT);
                    if (state.equals("RESOLVED") || c.resolvedAt() != null) {
                        resolved++;
                    }
                    if (c.rescueTime() != null) {
                        rescueSecondsSum += c.rescueTime().toMillis() / 1000.0;
                        rescueCount++;
                    }
                }
                out.put(EvaluationMetricKeys.RESOLVED_EMERGENCIES, metric(
                        EvaluationMetricKeys.RESOLVED_EMERGENCIES, resolved, "count of resolved emergencies",
                        ImprovementDirection.HIGHER_IS_BETTER));
                if (rescueCount > 0) {
                    out.put(EvaluationMetricKeys.RESCUE_TIME_SECONDS, metric(
                            EvaluationMetricKeys.RESCUE_TIME_SECONDS, rescueSecondsSum / rescueCount,
                            "mean rescue time seconds", ImprovementDirection.LOWER_IS_BETTER));
                }
            }
        } catch (RuntimeException ignored) {
        }

        return out;
    }

    private EvaluationMetricValue metric(String key, double value, String method, ImprovementDirection dir) {
        return new EvaluationMetricValue(key, EvaluationMetricKeys.displayName(key), EvaluationMetricKeys.unit(key),
                value, method, dir);
    }
}
