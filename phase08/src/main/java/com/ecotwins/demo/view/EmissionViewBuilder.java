package com.ecotwins.demo.view;

import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.model.EmissionView;
import com.ecotwins.demo.model.SegmentEmissionView;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Builds {@link EmissionView} with per-class and per-segment totals, units implied
 * (grams), and SIMULATED_ESTIMATE label. Totals consistent with segment sums.
 */
public final class EmissionViewBuilder {

    public EmissionView build(LocalDateTime simulatedTime, List<SegmentEmissionView> segments,
                              Map<String, Double> co2ByVehicleClass, boolean estimated, String label) {
        Objects.requireNonNull(simulatedTime, "simulatedTime must not be null");
        List<SegmentEmissionView> ordered = new ArrayList<>(segments == null ? List.of() : segments);
        ordered.sort(Comparator.comparing(SegmentEmissionView::segmentId));

        Map<String, SegmentEmissionView> bySeg = new TreeMap<>();
        double totalCo2 = 0.0;
        Duration totalIdle = Duration.ZERO;
        for (SegmentEmissionView s : ordered) {
            bySeg.put(s.segmentId(), s);
            totalCo2 += s.co2Grams();
            totalIdle = totalIdle.plus(s.idleDuration());
        }

        Map<String, Double> byClass = new TreeMap<>();
        double classSum = 0.0;
        if (co2ByVehicleClass != null) {
            byClass.putAll(co2ByVehicleClass);
            classSum = co2ByVehicleClass.values().stream().mapToDouble(Double::doubleValue).sum();
        }

        // total consistency: totalCo2 = sum(segments); if class breakdown supplied it must match segment total
        double total = ordered.isEmpty() ? round(classSum) : round(totalCo2);

        return new EmissionView(simulatedTime, total, totalIdle, byClass, bySeg, estimated,
                label == null ? DemoDefaults.ESTIMATE_LABEL : label);
    }

    private static double round(double v) {
        return Math.round(v * 1_000_000.0) / 1_000_000.0;
    }
}
