package com.ecotwins.demo.view;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SecurityRejectionVisibilityTest {

    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");
    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void rejectionsShownWithReason() {
        // unregistered, altered, replayed, expired, unauthorized, wrong-signature
        List<SecurityEventView> events = List.of(
                rej("UNREGISTERED", SecurityEventType.SENDER_AUTHENTICATION),
                rej("altered message", SecurityEventType.INTEGRITY_CHECK),
                rej("replayed", SecurityEventType.REPLAY_CHECK),
                rej("expired", SecurityEventType.ADMIN_DECISION_VERIFICATION),
                rej("unauthorized", SecurityEventType.ADMIN_DECISION_VERIFICATION),
                rej("wrong signature", SecurityEventType.SIGNAL_COMMAND_VERIFICATION));
        SecurityViewBuilder b = new SecurityViewBuilder();
        var v = b.build(T, events);
        assertEquals(6, v.rejectedCount());
        assertTrue(v.events().stream().allMatch(e -> e.outcome() == VerificationOutcome.REJECTED));
        assertTrue(v.events().stream().allMatch(e -> e.reason() != null && !e.reason().isBlank()));
    }

    private SecurityEventView rej(String reason, SecurityEventType type) {
        return new SecurityEventView("E-" + reason.hashCode(), type, R, T, "A", "S", VerificationOutcome.REJECTED, reason, false);
    }
}
