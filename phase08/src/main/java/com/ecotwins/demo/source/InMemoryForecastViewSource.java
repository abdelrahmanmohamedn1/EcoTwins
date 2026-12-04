package com.ecotwins.demo.source;

import com.ecotwins.demo.model.ForecastView;
import com.ecotwins.demo.model.PredictedEventView;
import com.ecotwins.demo.model.ViewAvailability;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Mutable in-memory {@link ForecastViewSource}. */
public final class InMemoryForecastViewSource implements ForecastViewSource {

    private ViewAvailability<ForecastView> forecast;
    private List<PredictedEventView> predictedEvents = new ArrayList<>();
    private LocalDateTime simulatedTime;

    public InMemoryForecastViewSource() {
        this.simulatedTime = LocalDateTime.of(2026, 1, 1, 8, 0);
        this.forecast = ViewAvailability.unavailable("no forecast set", simulatedTime);
    }

    public void setForecast(ViewAvailability<ForecastView> forecast) {
        this.forecast = forecast;
    }

    public void setForecastAvailable(ForecastView view) {
        this.forecast = ViewAvailability.available(view, view.horizonStart());
    }

    /** Helper: set horizon/confidence forecast. */
    public void setForecast(LocalDateTime horizonStart, LocalDateTime horizonEnd, String confidence) {
        ForecastView v = new ForecastView("FC-1", horizonStart, horizonEnd, confidence, "ACTIVE",
                List.of(), true, com.ecotwins.demo.config.DemoDefaults.SIMULATED_LABEL);
        this.forecast = ViewAvailability.available(v, horizonStart);
    }

    public void setPredictedEvents(List<PredictedEventView> events) {
        this.predictedEvents = new ArrayList<>(events);
    }

    /** Helper: add multiple predicted events. */
    public void addPredictedEvent(PredictedEventView event) {
        this.predictedEvents.add(event);
    }

    public void setSimulatedTime(LocalDateTime simulatedTime) {
        this.simulatedTime = simulatedTime;
    }

    @Override
    public ViewAvailability<ForecastView> forecastView(LocalDateTime simulatedNow) {
        return forecast;
    }

    @Override
    public List<PredictedEventView> activePredictedEvents() {
        return Collections.unmodifiableList(new ArrayList<>(predictedEvents));
    }

    @Override
    public LocalDateTime currentSimulatedTime() {
        return simulatedTime;
    }
}
