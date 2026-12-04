package com.ecotwins.demo.view;

import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.model.ForecastSegmentView;
import com.ecotwins.demo.model.ForecastView;
import com.ecotwins.demo.model.PredictedEventView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Builds {@link ForecastView} and a separate immutable list of
 * {@link PredictedEventView}. Predicted events are never Active Emergencies.
 * Deterministic ordering by segment id then onset.
 */
public final class ForecastViewBuilder {

    public ForecastView buildForecast(String forecastId, java.time.LocalDateTime horizonStart,
                                      java.time.LocalDateTime horizonEnd, String confidence, String status,
                                      List<ForecastSegmentView> segments, boolean simulated, String label) {
        List<ForecastSegmentView> ordered = new ArrayList<>(segments == null ? List.of() : segments);
        ordered.sort(Comparator.comparing(ForecastSegmentView::segmentId));
        return new ForecastView(forecastId, horizonStart, horizonEnd, confidence, status, ordered,
                simulated, label == null ? DemoDefaults.SIMULATED_LABEL : label);
    }

    public List<PredictedEventView> orderEvents(List<PredictedEventView> events) {
        Objects.requireNonNull(events, "events must not be null");
        List<PredictedEventView> ordered = new ArrayList<>(events);
        ordered.sort(Comparator.comparing(PredictedEventView::segmentId, Comparator.nullsFirst(String::compareTo))
                .thenComparing(PredictedEventView::predictedOnset)
                .thenComparing(PredictedEventView::eventId));
        return java.util.Collections.unmodifiableList(ordered);
    }
}
