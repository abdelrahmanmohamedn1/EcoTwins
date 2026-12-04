package com.ecotwins.demo.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Predicted Event view. Never an Active Emergency.
 *
 * @param eventId        nonblank event id
 * @param eventType      predicted event type
 * @param segmentId      segment id
 * @param predictedOnset non-null predicted onset
 * @param predictedEnd   non-null predicted end (>= onset)
 * @param severity       severity label
 * @param confidence     confidence label
 * @param state          predicted-event state
 */
public record PredictedEventView(
        String eventId,
        String eventType,
        String segmentId,
        LocalDateTime predictedOnset,
        LocalDateTime predictedEnd,
        String severity,
        String confidence,
        String state) {

    public PredictedEventView {
        SegmentTrafficView.requireNonBlank(eventId, "eventId");
        Objects.requireNonNull(predictedOnset, "predictedOnset must not be null");
        Objects.requireNonNull(predictedEnd, "predictedEnd must not be null");
        if (predictedEnd.isBefore(predictedOnset)) {
            throw new IllegalArgumentException("predictedEnd must not be before predictedOnset");
        }
    }
}
