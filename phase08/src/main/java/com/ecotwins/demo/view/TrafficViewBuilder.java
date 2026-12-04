package com.ecotwins.demo.view;

import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.model.SegmentTrafficView;
import com.ecotwins.demo.model.TrafficView;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Builds {@link TrafficView} from own segment values; deterministic segment order;
 * display aggregation only. No emergency/rescue types. No mutation of inputs.
 */
public final class TrafficViewBuilder {

    public TrafficView build(LocalDateTime simulatedTime, List<SegmentTrafficView> segments, boolean simulated, String label) {
        Objects.requireNonNull(simulatedTime, "simulatedTime must not be null");
        List<SegmentTrafficView> ordered = new ArrayList<>(segments == null ? List.of() : segments);
        ordered.sort(Comparator.comparing(SegmentTrafficView::segmentId));

        Map<String, SegmentTrafficView> byId = new TreeMap<>();
        int totalVehicles = 0;
        double weightedSpeed = 0.0;
        double totalDensity = 0.0;
        for (SegmentTrafficView s : ordered) {
            byId.put(s.segmentId(), s);
            totalVehicles += s.vehicleCount();
            weightedSpeed += s.averageSpeedKph() * s.vehicleCount();
            totalDensity += s.densityVehiclesPerKm();
        }
        double averageSpeed = totalVehicles > 0 ? weightedSpeed / totalVehicles
                : ordered.isEmpty() ? 0.0 : ordered.stream().mapToDouble(SegmentTrafficView::averageSpeedKph).average().orElse(0.0);
        double averageDensity = ordered.isEmpty() ? 0.0 : totalDensity / ordered.size();

        return new TrafficView(simulatedTime, totalVehicles, round(averageSpeed), round(averageDensity),
                byId, simulated, label == null ? DemoDefaults.SIMULATED_LABEL : label);
    }

    private static double round(double v) {
        return Math.round(v * 1_000_000.0) / 1_000_000.0;
    }
}
