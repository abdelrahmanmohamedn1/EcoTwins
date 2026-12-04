package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.model.SecurityStatusView;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SecurityViewBuilderTest {

    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");
    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    private SecurityEventView ev(String id, SecurityEventType type, VerificationOutcome outcome, Instant at) {
        return new SecurityEventView(id, type, at, T, "A", "S", outcome, null, false);
    }

    @Test
    void orderingCountsRejectedAvailability() {
        SecurityViewBuilder b = new SecurityViewBuilder();
        SecurityStatusView v = b.build(T, List.of(
                ev("E2", SecurityEventType.REPLAY_CHECK, VerificationOutcome.REJECTED, R.plusSeconds(1)),
                ev("E1", SecurityEventType.SENDER_AUTHENTICATION, VerificationOutcome.PASSED, R)));
        assertEquals(List.of("E1", "E2"), v.events().stream().map(SecurityEventView::eventId).toList()); // real time then id
        assertEquals(Integer.valueOf(1), v.countsByType().get(SecurityEventType.REPLAY_CHECK));
        assertEquals(1, v.rejectedCount());
        assertEquals(DataAvailability.AVAILABLE, v.availability());
    }

    @Test
    void emptyAndUnavailableExplicit() {
        SecurityViewBuilder b = new SecurityViewBuilder();
        assertTrue(b.build(T, List.of()).events().isEmpty());
        assertEquals(DataAvailability.UNAVAILABLE, b.unavailable(T, "x").availability());
    }
}
