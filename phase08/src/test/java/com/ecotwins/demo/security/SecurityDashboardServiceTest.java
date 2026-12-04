package com.ecotwins.demo.security;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.model.SecurityStatusView;
import com.ecotwins.demo.source.InMemorySecurityViewSource;
import com.ecotwins.demo.source.SecurityViewSource;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SecurityDashboardServiceTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void assemblyRedactionFailureIsolationCounts() {
        InMemorySecurityViewSource src = new InMemorySecurityViewSource();
        src.addEvent(DemoTestFixtures.securityEvent("E1", SecurityEventType.SENDER_AUTHENTICATION, VerificationOutcome.PASSED));
        src.addEvent(DemoTestFixtures.securityEvent("E2", SecurityEventType.REPLAY_CHECK, VerificationOutcome.REJECTED));
        SecurityDashboardService svc = new SecurityDashboardService(src);
        SecurityStatusView v = svc.snapshot(T);
        assertEquals(2, v.events().size());
        assertEquals(1, v.rejectedCount());
        assertEquals(Integer.valueOf(1), v.countsByType().get(SecurityEventType.SENDER_AUTHENTICATION));
    }

    @Test
    void sourceFailureUnavailable() {
        SecurityViewSource throwing = new SecurityViewSource() {
            @Override public List<SecurityEventView> events() { throw new RuntimeException("boom"); }
        };
        SecurityDashboardService svc = new SecurityDashboardService(throwing);
        SecurityStatusView v = svc.snapshot(T);
        assertEquals(com.ecotwins.demo.model.DataAvailability.UNAVAILABLE, v.availability());
    }
}
