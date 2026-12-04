package com.ecotwins.demo.view;

import com.ecotwins.demo.model.ForecastView;
import com.ecotwins.demo.model.PredictedEventView;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ForecastViewBuilderTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void horizonConfidenceSegmentsStatusSimulationLabel() {
        ForecastViewBuilder b = new ForecastViewBuilder();
        ForecastView v = b.buildForecast("F1", T, T.plusMinutes(30), "HIGH", "ACTIVE", List.of(), true, null);
        assertEquals(T, v.horizonStart());
        assertEquals(T.plusMinutes(30), v.horizonEnd());
        assertEquals("HIGH", v.confidence());
        assertEquals("ACTIVE", v.status());
        assertTrue(v.simulated());
        assertEquals("SIMULATED", v.label());
    }

    @Test
    void predictedEventsSeparateOrderedBySegmentAndOnset() {
        ForecastViewBuilder b = new ForecastViewBuilder();
        List<PredictedEventView> events = b.orderEvents(List.of(
                new PredictedEventView("E2", "CONGESTION", "SEG-1", T.plusMinutes(5), T.plusMinutes(10), "m", "c", "PREDICTED"),
                new PredictedEventView("E1", "BLOCKAGE", "SEG-1", T, T.plusMinutes(10), "m", "c", "PREDICTED"),
                new PredictedEventView("E3", "CONGESTION", "SEG-0", T, T.plusMinutes(10), "m", "c", "PREDICTED")));
        assertEquals(List.of("E3", "E1", "E2"), events.stream().map(PredictedEventView::eventId).toList());
        assertThrows(UnsupportedOperationException.class, () -> events.add(null));
    }
}
