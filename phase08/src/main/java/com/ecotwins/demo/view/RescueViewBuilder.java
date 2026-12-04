package com.ecotwins.demo.view;

import com.ecotwins.demo.model.RescueCaseView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Builds rescue case views incl. route history, unreachable, progress, Rescue
 * Time, resolution. Deterministic ordering. No source mutation.
 */
public final class RescueViewBuilder {

    private final RescueTimePresenter rescueTimePresenter = new RescueTimePresenter();
    private final UnreachablePresenter unreachablePresenter = new UnreachablePresenter();

    public List<RescueCaseView> order(List<RescueCaseView> cases) {
        List<RescueCaseView> ordered = new ArrayList<>(cases == null ? List.of() : cases);
        ordered.sort(Comparator.comparing(RescueCaseView::activeEmergencyId));
        List<RescueCaseView> out = new ArrayList<>();
        for (RescueCaseView c : ordered) {
            out.add(normalize(c));
        }
        return java.util.Collections.unmodifiableList(out);
    }

    public RescueCaseView normalize(RescueCaseView c) {
        if (unreachablePresenter.isUnreachable(c)) {
            return unreachablePresenter.present(c);
        }
        // ensure rescue time only when arrived
        if (!rescueTimePresenter.isArrived(c) && c.rescueTime() != null) {
            return new RescueCaseView(c.activeEmergencyId(), c.acceptedReportId(), c.incidentSegmentId(),
                    c.severity(), c.state(), c.currentRouteId(), c.routeSegments(), c.predictedTravelTime(),
                    c.estimatedArrivalTime(), c.supersededRouteIds(), null, c.arrivalTime(),
                    c.resolutionOutcome(), c.resolvedAt(), com.ecotwins.demo.security.SensitiveFieldGuard.sanitize(c.lastFailureReason()));
        }
        return c;
    }
}
