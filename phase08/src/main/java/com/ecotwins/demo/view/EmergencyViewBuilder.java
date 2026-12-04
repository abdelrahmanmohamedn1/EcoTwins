package com.ecotwins.demo.view;

import com.ecotwins.demo.model.ActiveEmergencyView;
import com.ecotwins.demo.model.ReportView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Builds report + Active Emergency views without descriptions; deterministic
 * ordering by acceptance time then id. No forecast/control/crypto types.
 */
public final class EmergencyViewBuilder {

    public List<ReportView> orderReports(List<ReportView> reports) {
        List<ReportView> ordered = new ArrayList<>(reports == null ? List.of() : reports);
        ordered.sort(Comparator.comparing(ReportView::receivedSimulatedAt).thenComparing(ReportView::reportId));
        return java.util.Collections.unmodifiableList(ordered);
    }

    public List<ActiveEmergencyView> orderEmergencies(List<ActiveEmergencyView> emergencies) {
        List<ActiveEmergencyView> ordered = new ArrayList<>(emergencies == null ? List.of() : emergencies);
        ordered.sort(Comparator.comparing(ActiveEmergencyView::acceptedSimulatedAt).thenComparing(ActiveEmergencyView::activeEmergencyId));
        return java.util.Collections.unmodifiableList(ordered);
    }
}
