package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.UrgencyEntryView;
import com.ecotwins.demo.model.UrgencyOrderView;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UrgencyOrderViewTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void rankOrderEligibilityDeterministicTie() {
        UrgencyOrderViewBuilder b = new UrgencyOrderViewBuilder();
        UrgencyOrderView v = b.build(T, List.of(
                new UrgencyEntryView(2, "AE-B", "MEDIUM", Duration.ofMinutes(5), Duration.ofMinutes(1), "waiting"),
                new UrgencyEntryView(1, "AE-A", "HIGH", Duration.ofMinutes(4), Duration.ZERO, "severity first")));
        assertEquals(List.of("AE-A", "AE-B"), v.entries().stream().map(UrgencyEntryView::activeEmergencyId).toList());
        assertEquals(1, v.entries().get(0).rank());
        assertEquals("severity first", v.entries().get(0).eligibilityReason());
    }

    @Test
    void emptyAndUnavailableExplicit() {
        UrgencyOrderViewBuilder b = new UrgencyOrderViewBuilder();
        assertEquals(DataAvailability.AVAILABLE, b.empty(T).availability());
        assertTrue(b.empty(T).entries().isEmpty());
        assertEquals(DataAvailability.UNAVAILABLE, b.unavailable(T, "x").availability());
    }
}
