package com.ecotwins.demo.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Rescue case view. Unreachable cases show no route/ETA/arrival/Rescue Time and
 * retain the failure reason; Rescue Time appears only once arrived/resolved.
 *
 * @param activeEmergencyId    nonblank id
 * @param acceptedReportId     accepted report id
 * @param incidentSegmentId    incident segment
 * @param severity             severity label
 * @param state                rescue state (e.g. DISPATCHED/EN_ROUTE/ARRIVED/RESOLVED/UNREACHABLE)
 * @param currentRouteId       current route id (nullable)
 * @param routeSegments        immutable current route segments
 * @param predictedTravelTime  predicted travel time (nullable)
 * @param estimatedArrivalTime estimated arrival (nullable)
 * @param supersededRouteIds   immutable superseded route ids
 * @param rescueTime           rescue time once arrived/resolved (nullable)
 * @param arrivalTime          arrival time (nullable)
 * @param resolutionOutcome    resolution outcome (nullable)
 * @param resolvedAt           resolution time (nullable)
 * @param lastFailureReason    last failure reason e.g. UNREACHABLE (nullable; sanitized)
 */
public record RescueCaseView(
        String activeEmergencyId,
        String acceptedReportId,
        String incidentSegmentId,
        String severity,
        String state,
        String currentRouteId,
        List<String> routeSegments,
        Duration predictedTravelTime,
        LocalDateTime estimatedArrivalTime,
        List<String> supersededRouteIds,
        Duration rescueTime,
        LocalDateTime arrivalTime,
        String resolutionOutcome,
        LocalDateTime resolvedAt,
        String lastFailureReason) {

    public RescueCaseView {
        SegmentTrafficView.requireNonBlank(activeEmergencyId, "activeEmergencyId");
        routeSegments = copy(routeSegments);
        supersededRouteIds = copy(supersededRouteIds);
    }

    private static List<String> copy(List<String> in) {
        List<String> c = new ArrayList<>();
        if (in != null) {
            c.addAll(in);
        }
        return Collections.unmodifiableList(c);
    }
}
