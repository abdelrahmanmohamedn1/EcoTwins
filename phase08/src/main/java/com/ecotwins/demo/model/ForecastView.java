package com.ecotwins.demo.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Forecast view. A forecast is NOT an Active Emergency.
 *
 * @param forecastId   nonblank forecast id
 * @param horizonStart non-null horizon start
 * @param horizonEnd   non-null horizon end (>= horizonStart)
 * @param confidence   confidence label
 * @param status       status label
 * @param segments     immutable segment list
 * @param simulated    simulated data
 * @param label        label (e.g. SIMULATED)
 */
public record ForecastView(
        String forecastId,
        LocalDateTime horizonStart,
        LocalDateTime horizonEnd,
        String confidence,
        String status,
        List<ForecastSegmentView> segments,
        boolean simulated,
        String label) {

    public ForecastView {
        SegmentTrafficView.requireNonBlank(forecastId, "forecastId");
        Objects.requireNonNull(horizonStart, "horizonStart must not be null");
        Objects.requireNonNull(horizonEnd, "horizonEnd must not be null");
        if (horizonEnd.isBefore(horizonStart)) {
            throw new IllegalArgumentException("horizonEnd must not be before horizonStart");
        }
        Objects.requireNonNull(label, "label must not be null");
        List<ForecastSegmentView> copy = new ArrayList<>();
        if (segments != null) {
            copy.addAll(segments);
        }
        segments = Collections.unmodifiableList(copy);
    }
}
