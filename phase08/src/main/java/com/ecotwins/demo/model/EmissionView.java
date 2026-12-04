package com.ecotwins.demo.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Aggregate idle-emission view.
 *
 * @param simulatedTime     non-null simulated time
 * @param totalCo2Grams     total idle CO2 grams (>= 0)
 * @param totalIdleDuration total idle duration (non-negative)
 * @param co2ByVehicleClass immutable per-class CO2 map
 * @param bySegment         immutable per-segment map
 * @param estimated         data is an estimate (not measured)
 * @param label             label (e.g. SIMULATED_ESTIMATE)
 */
public record EmissionView(
        LocalDateTime simulatedTime,
        double totalCo2Grams,
        Duration totalIdleDuration,
        Map<String, Double> co2ByVehicleClass,
        Map<String, SegmentEmissionView> bySegment,
        boolean estimated,
        String label) {

    public EmissionView {
        Objects.requireNonNull(simulatedTime, "simulatedTime must not be null");
        SegmentTrafficView.requireNonNegative(totalCo2Grams, "totalCo2Grams");
        Objects.requireNonNull(totalIdleDuration, "totalIdleDuration must not be null");
        if (totalIdleDuration.isNegative()) {
            throw new IllegalArgumentException("totalIdleDuration must not be negative");
        }
        Objects.requireNonNull(label, "label must not be null");

        Map<String, Double> classCopy = new TreeMap<>();
        if (co2ByVehicleClass != null) {
            classCopy.putAll(co2ByVehicleClass);
        }
        co2ByVehicleClass = Collections.unmodifiableMap(new LinkedHashMap<>(classCopy));

        Map<String, SegmentEmissionView> segCopy = new TreeMap<>();
        if (bySegment != null) {
            segCopy.putAll(bySegment);
        }
        bySegment = Collections.unmodifiableMap(new LinkedHashMap<>(segCopy));
    }
}
