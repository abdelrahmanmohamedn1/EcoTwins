package com.ecotwins.demo.view;

import com.ecotwins.demo.model.RescueCaseView;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RescueRouteViewTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void currentRouteSegmentsPredictedTimeEtaVersionSuperseded() {
        RescueCaseView rc = new RescueCaseView("AE1", "R1", "SEG-1", "HIGH", "EN_ROUTE", "ROUTE-2", List.of("SEG-A", "SEG-B"),
                Duration.ofMinutes(4), T.plusMinutes(4), List.of("ROUTE-1"), null, null, null, null, null);
        assertEquals("ROUTE-2", rc.currentRouteId());
        assertEquals(List.of("SEG-A", "SEG-B"), rc.routeSegments());
        assertEquals(Duration.ofMinutes(4), rc.predictedTravelTime());
        assertEquals(T.plusMinutes(4), rc.estimatedArrivalTime());
        assertEquals(List.of("ROUTE-1"), rc.supersededRouteIds()); // route history
    }
}
