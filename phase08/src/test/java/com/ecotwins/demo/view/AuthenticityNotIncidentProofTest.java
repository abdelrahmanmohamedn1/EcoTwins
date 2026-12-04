package com.ecotwins.demo.view;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticityNotIncidentProofTest {

    @Test
    void authenticReportNotPresentedAsProofIncidentOccurred() {
        // a PASSED sender-authentication security event does not assert any incident
        SecurityEventView auth = new SecurityEventView("E1", SecurityEventType.SENDER_AUTHENTICATION,
                Instant.parse("2026-01-01T08:00:00Z"), LocalDateTime.of(2026, 1, 1, 8, 0), "SENDER", "REPORT-1",
                VerificationOutcome.PASSED, null, false);
        var view = new SecurityViewBuilder().build(LocalDateTime.of(2026, 1, 1, 8, 0), List.of(auth));
        // security view only carries verification; no incident-confirmation field
        String s = view.toString();
        assertFalse(s.toLowerCase().contains("incident confirmed"));
        assertFalse(s.toLowerCase().contains("incidentoccurred"));
        // no active emergency created from a security event alone
        assertEquals(1, view.events().size());
    }
}
