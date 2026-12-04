package com.ecotwins.demo.view;

import com.ecotwins.demo.model.RescueCaseView;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RescueTimeViewTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    private RescueCaseView rc(String state, Duration rescueTime, LocalDateTime arrival) {
        return new RescueCaseView("AE1", "R1", "S", "HIGH", state, "ROUTE", List.of(), null, null, List.of(),
                rescueTime, arrival, null, null, null);
    }

    @Test
    void noRescueTimeBeforeArrivalExactlyOneAfter() {
        RescueTimePresenter p = new RescueTimePresenter();
        assertNull(p.rescueTime(rc("EN_ROUTE", Duration.ofMinutes(5), null)));
        assertFalse(p.hasFinalRescueTime(rc("EN_ROUTE", Duration.ofMinutes(5), null)));
        RescueCaseView arrived = rc("ARRIVED", Duration.ofMinutes(5), T);
        assertEquals(Duration.ofMinutes(5), p.rescueTime(arrived)); // source duration preserved exactly
        assertTrue(p.hasFinalRescueTime(arrived));
    }
}
