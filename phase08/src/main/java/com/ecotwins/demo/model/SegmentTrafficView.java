package com.ecotwins.demo.model;

import java.util.Objects;

/**
 * Traffic view for one road segment.
 *
 * @param segmentId             nonblank segment id
 * @param vehicleCount          vehicles on segment (>= 0)
 * @param averageSpeedKph       average speed km/h (>= 0)
 * @param densityVehiclesPerKm  density vehicles/km (>= 0)
 * @param congestionLevel       congestion label
 * @param blocked               segment blocked
 * @param stale                 data stale
 * @param sourceReadingId       source reading id (nullable)
 * @param availability          availability of this segment's data
 * @param unavailableReason     reason when not available (nullable)
 */
public record SegmentTrafficView(
        String segmentId,
        int vehicleCount,
        double averageSpeedKph,
        double densityVehiclesPerKm,
        String congestionLevel,
        boolean blocked,
        boolean stale,
        String sourceReadingId,
        DataAvailability availability,
        String unavailableReason) {

    public SegmentTrafficView {
        requireNonBlank(segmentId, "segmentId");
        if (vehicleCount < 0) {
            throw new IllegalArgumentException("vehicleCount must be >= 0");
        }
        requireNonNegative(averageSpeedKph, "averageSpeedKph");
        requireNonNegative(densityVehiclesPerKm, "densityVehiclesPerKm");
        Objects.requireNonNull(congestionLevel, "congestionLevel must not be null");
        Objects.requireNonNull(availability, "availability must not be null");
    }

    static void requireNonBlank(String s, String name) {
        Objects.requireNonNull(s, name + " must not be null");
        if (s.isBlank()) {
            throw new IllegalArgumentException(name + " must be nonblank");
        }
    }

    static void requireNonNegative(double v, String name) {
        if (Double.isNaN(v) || v < 0) {
            throw new IllegalArgumentException(name + " must be >= 0");
        }
    }
}
