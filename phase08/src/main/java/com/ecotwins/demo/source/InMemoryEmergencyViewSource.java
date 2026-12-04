package com.ecotwins.demo.source;

import com.ecotwins.demo.model.ActiveEmergencyView;
import com.ecotwins.demo.model.ReportView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Mutable in-memory {@link EmergencyViewSource}. */
public final class InMemoryEmergencyViewSource implements EmergencyViewSource {

    private List<ReportView> reports = new ArrayList<>();
    private List<ActiveEmergencyView> activeEmergencies = new ArrayList<>();

    public void setReports(List<ReportView> reports) {
        this.reports = new ArrayList<>(reports);
    }

    public void setActiveEmergencies(List<ActiveEmergencyView> activeEmergencies) {
        this.activeEmergencies = new ArrayList<>(activeEmergencies);
    }

    /** Helper: add multiple emergencies. */
    public void addActiveEmergency(ActiveEmergencyView emergency) {
        this.activeEmergencies.add(emergency);
    }

    /** Helper: add a report. */
    public void addReport(ReportView report) {
        this.reports.add(report);
    }

    @Override
    public List<ReportView> reports() {
        return Collections.unmodifiableList(new ArrayList<>(reports));
    }

    @Override
    public List<ActiveEmergencyView> activeEmergencies() {
        return Collections.unmodifiableList(new ArrayList<>(activeEmergencies));
    }
}
