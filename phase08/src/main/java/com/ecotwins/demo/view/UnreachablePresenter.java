package com.ecotwins.demo.view;

import com.ecotwins.demo.model.RescueCaseView;

/**
 * Unreachable cases remain active, show no current route/ETA/arrival/Rescue
 * Time, and retain the failure reason. Nothing is fabricated.
 */
public final class UnreachablePresenter {

    public boolean isUnreachable(RescueCaseView rescueCase) {
        if (rescueCase == null) {
            return false;
        }
        String state = rescueCase.state();
        if (state != null && state.toUpperCase(java.util.Locale.ROOT).contains("UNREACHABLE")) {
            return true;
        }
        return rescueCase.lastFailureReason() != null
                && rescueCase.lastFailureReason().toUpperCase(java.util.Locale.ROOT).contains("UNREACHABLE");
    }

    /** Produce a cleaned view for an unreachable case: no route/ETA/arrival/rescue time. */
    public RescueCaseView present(RescueCaseView rescueCase) {
        if (!isUnreachable(rescueCase)) {
            return rescueCase;
        }
        return new RescueCaseView(
                rescueCase.activeEmergencyId(),
                rescueCase.acceptedReportId(),
                rescueCase.incidentSegmentId(),
                rescueCase.severity(),
                rescueCase.state(),
                null,                 // no current route
                java.util.List.of(),  // no route segments
                null,                 // no predicted travel time
                null,                 // no ETA
                rescueCase.supersededRouteIds(),
                null,                 // no rescue time
                null,                 // no arrival
                rescueCase.resolutionOutcome(),
                rescueCase.resolvedAt(),
                rescueCase.lastFailureReason() == null ? "UNREACHABLE" : rescueCase.lastFailureReason());
    }
}
