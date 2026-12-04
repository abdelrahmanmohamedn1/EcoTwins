package com.ecotwins.demo.model;

import java.time.Duration;

/**
 * One urgency-order entry.
 *
 * @param rank              rank (>= 1)
 * @param activeEmergencyId nonblank id
 * @param severity          severity label
 * @param estimatedArrivalTime estimated arrival duration
 * @param waitingTime       waiting duration
 * @param eligibilityReason eligibility reason
 */
public record UrgencyEntryView(
        int rank,
        String activeEmergencyId,
        String severity,
        Duration estimatedArrivalTime,
        Duration waitingTime,
        String eligibilityReason) {

    public UrgencyEntryView {
        if (rank < 1) {
            throw new IllegalArgumentException("rank must be >= 1");
        }
        SegmentTrafficView.requireNonBlank(activeEmergencyId, "activeEmergencyId");
    }
}
