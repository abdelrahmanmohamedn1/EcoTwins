package com.ecotwins.demo.model;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Aggregate traffic view.
 *
 * @param simulatedTime           non-null simulated time
 * @param totalVehicles           total vehicles (>= 0)
 * @param averageSpeedKph         average speed km/h (>= 0)
 * @param averageDensityVehiclesPerKm average density (>= 0)
 * @param segments                immutable segment map (deterministic order)
 * @param simulated               data is simulated
 * @param label                   label (e.g. SIMULATED)
 */
public record TrafficView(
        LocalDateTime simulatedTime,
        int totalVehicles,
        double averageSpeedKph,
        double averageDensityVehiclesPerKm,
        Map<String, SegmentTrafficView> segments,
        boolean simulated,
        String label) {

    public TrafficView {
        Objects.requireNonNull(simulatedTime, "simulatedTime must not be null");
        if (totalVehicles < 0) {
            throw new IllegalArgumentException("totalVehicles must be >= 0");
        }
        SegmentTrafficView.requireNonNegative(averageSpeedKph, "averageSpeedKph");
        SegmentTrafficView.requireNonNegative(averageDensityVehiclesPerKm, "averageDensityVehiclesPerKm");
        Objects.requireNonNull(label, "label must not be null");
        Map<String, SegmentTrafficView> copy = new TreeMap<>();
        if (segments != null) {
            copy.putAll(segments);
        }
        segments = Collections.unmodifiableMap(new LinkedHashMap<>(copy));
    }
}
