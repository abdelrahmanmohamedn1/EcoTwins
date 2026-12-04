package com.ecotwins.demo.model;

import java.time.Duration;
import java.util.Objects;

/**
 * Idle-emission view for one segment.
 *
 * @param segmentId          nonblank segment id
 * @param co2Grams           idle CO2 grams (>= 0)
 * @param idleDuration       idle duration (non-negative, non-null)
 * @param availability       availability
 * @param unavailableReason  reason when unavailable (nullable)
 */
public record SegmentEmissionView(
        String segmentId,
        double co2Grams,
        Duration idleDuration,
        DataAvailability availability,
        String unavailableReason) {

    public SegmentEmissionView {
        SegmentTrafficView.requireNonBlank(segmentId, "segmentId");
        SegmentTrafficView.requireNonNegative(co2Grams, "co2Grams");
        Objects.requireNonNull(idleDuration, "idleDuration must not be null");
        if (idleDuration.isNegative()) {
            throw new IllegalArgumentException("idleDuration must not be negative");
        }
        Objects.requireNonNull(availability, "availability must not be null");
    }
}
