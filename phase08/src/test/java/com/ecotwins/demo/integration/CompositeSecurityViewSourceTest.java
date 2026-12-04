package com.ecotwins.demo.integration;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;
import com.ecotwins.demo.source.SecurityViewSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CompositeSecurityViewSourceTest {

    private SecurityEventView ev(String id, Instant at) {
        return new SecurityEventView(id, SecurityEventType.SENDER_AUTHENTICATION, at, LocalDateTime.of(2026, 1, 1, 8, 0), "A", "S", VerificationOutcome.PASSED, null, false);
    }

    @Test
    void combinesSortsIsolatesFailingAdapter() {
        Instant r = Instant.parse("2026-01-01T08:00:00Z");
        SecurityViewSource good = () -> List.of(ev("E2", r.plusSeconds(1)), ev("E1", r));
        SecurityViewSource failing = () -> { throw new RuntimeException("boom"); };
        SecurityViewSource good2 = () -> List.of(ev("E3", r.plusSeconds(2)));
        CompositeSecurityViewSource composite = new CompositeSecurityViewSource(List.of(good, failing, good2));
        List<SecurityEventView> events = composite.events();
        assertEquals(List.of("E1", "E2", "E3"), events.stream().map(SecurityEventView::eventId).toList()); // sorted + isolated
    }
}
