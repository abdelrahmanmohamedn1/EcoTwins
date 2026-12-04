package com.ecotwins.demo.view;

import com.ecotwins.demo.model.RescueCaseView;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UnreachableViewTest {

    @Test
    void unreachableRemainsActiveNoRouteNoArrivalNoRescueTimeNoFabrication() {
        UnreachablePresenter p = new UnreachablePresenter();
        RescueCaseView unreachable = new RescueCaseView("AE1", "R1", "S", "HIGH", "UNREACHABLE", "ROUTE-X", List.of("A"),
                java.time.Duration.ofMinutes(1), java.time.LocalDateTime.of(2026, 1, 1, 8, 0), List.of("ROUTE-OLD"),
                java.time.Duration.ofMinutes(5), java.time.LocalDateTime.of(2026, 1, 1, 8, 5), null, null, "UNREACHABLE");
        assertTrue(p.isUnreachable(unreachable));
        RescueCaseView presented = p.present(unreachable);
        assertNull(presented.currentRouteId());
        assertTrue(presented.routeSegments().isEmpty());
        assertNull(presented.estimatedArrivalTime());
        assertNull(presented.arrivalTime());
        assertNull(presented.rescueTime());
        assertEquals("UNREACHABLE", presented.lastFailureReason());
        assertEquals("AE1", presented.activeEmergencyId()); // remains active
    }
}
