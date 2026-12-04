package com.ecotwins.demo.source;

import com.ecotwins.demo.model.ActiveEmergencyView;
import com.ecotwins.demo.model.ReportView;

import java.util.List;

/** Read-only emergency source (adapted from Phase 06 in integration). */
public interface EmergencyViewSource {

    List<ReportView> reports();

    List<ActiveEmergencyView> activeEmergencies();
}
