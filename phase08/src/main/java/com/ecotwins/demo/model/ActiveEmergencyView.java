package com.ecotwins.demo.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Active Emergency view (only created from an accepted Emergency Report upstream).
 *
 * @param activeEmergencyId    nonblank id
 * @param acceptedReportId     accepted report id
 * @param segmentId            incident segment
 * @param severity             severity label
 * @param acceptedSimulatedAt  non-null acceptance time
 * @param state                emergency state
 */
public record ActiveEmergencyView(
        String activeEmergencyId,
        String acceptedReportId,
        String segmentId,
        String severity,
        LocalDateTime acceptedSimulatedAt,
        String state) {

    public ActiveEmergencyView {
        SegmentTrafficView.requireNonBlank(activeEmergencyId, "activeEmergencyId");
        Objects.requireNonNull(acceptedSimulatedAt, "acceptedSimulatedAt must not be null");
    }
}
