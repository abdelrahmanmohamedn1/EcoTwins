package com.ecotwins.demo.model;

/**
 * Forecast for one segment.
 *
 * @param segmentId             nonblank segment id
 * @param predictedVehicleCount predicted vehicles (>= 0)
 * @param predictedSpeedKph     predicted speed km/h (>= 0)
 * @param predictedDensity      predicted density (>= 0)
 * @param congestionLevel       predicted congestion label
 * @param confidence            confidence label
 * @param predictedBlocked      predicted blocked
 */
public record ForecastSegmentView(
        String segmentId,
        int predictedVehicleCount,
        double predictedSpeedKph,
        double predictedDensity,
        String congestionLevel,
        String confidence,
        boolean predictedBlocked) {

    public ForecastSegmentView {
        SegmentTrafficView.requireNonBlank(segmentId, "segmentId");
        if (predictedVehicleCount < 0) {
            throw new IllegalArgumentException("predictedVehicleCount must be >= 0");
        }
        SegmentTrafficView.requireNonNegative(predictedSpeedKph, "predictedSpeedKph");
        SegmentTrafficView.requireNonNegative(predictedDensity, "predictedDensity");
    }
}
