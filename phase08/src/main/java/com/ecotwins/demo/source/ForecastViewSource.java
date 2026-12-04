package com.ecotwins.demo.source;

import com.ecotwins.demo.model.ForecastView;
import com.ecotwins.demo.model.PredictedEventView;
import com.ecotwins.demo.model.ViewAvailability;

import java.time.LocalDateTime;
import java.util.List;

/** Read-only forecast source (adapted from Phase 05 in integration). */
public interface ForecastViewSource {

    ViewAvailability<ForecastView> forecastView(LocalDateTime simulatedNow);

    List<PredictedEventView> activePredictedEvents();

    LocalDateTime currentSimulatedTime();
}
