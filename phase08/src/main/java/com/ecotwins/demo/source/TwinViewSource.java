package com.ecotwins.demo.source;

import com.ecotwins.demo.model.EmissionView;
import com.ecotwins.demo.model.TrafficView;
import com.ecotwins.demo.model.ViewAvailability;

import java.time.LocalDateTime;

/** Read-only traffic/emission source (adapted from Phase 04 in integration). */
public interface TwinViewSource {

    ViewAvailability<TrafficView> trafficView(LocalDateTime simulatedNow);

    ViewAvailability<EmissionView> emissionView(LocalDateTime simulatedNow);

    LocalDateTime currentSimulatedTime();
}
