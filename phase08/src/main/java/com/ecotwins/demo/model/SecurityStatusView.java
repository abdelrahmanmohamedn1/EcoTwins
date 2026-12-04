package com.ecotwins.demo.model;

import com.ecotwins.demo.security.SecurityEventType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Security status view.
 *
 * @param simulatedTime      non-null simulated time
 * @param events             immutable events (deterministic order)
 * @param countsByType       immutable counts per type
 * @param rejectedCount      number rejected (>= 0)
 * @param redactedCount      number with sensitive data redacted (>= 0)
 * @param availability       availability
 * @param unavailableReason  reason when unavailable (nullable)
 */
public record SecurityStatusView(
        LocalDateTime simulatedTime,
        List<SecurityEventView> events,
        Map<SecurityEventType, Integer> countsByType,
        int rejectedCount,
        int redactedCount,
        DataAvailability availability,
        String unavailableReason) {

    public SecurityStatusView {
        Objects.requireNonNull(simulatedTime, "simulatedTime must not be null");
        List<SecurityEventView> copy = new ArrayList<>();
        if (events != null) {
            copy.addAll(events);
        }
        events = Collections.unmodifiableList(copy);

        Map<SecurityEventType, Integer> counts = new EnumMap<>(SecurityEventType.class);
        if (countsByType != null) {
            counts.putAll(countsByType);
        }
        countsByType = Collections.unmodifiableMap(counts);

        if (rejectedCount < 0 || redactedCount < 0) {
            throw new IllegalArgumentException("counts must be >= 0");
        }
        Objects.requireNonNull(availability, "availability must not be null");
    }
}
