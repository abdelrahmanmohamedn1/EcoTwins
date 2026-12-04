package com.ecotwins.demo.security;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.model.SecurityStatusView;
import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.view.SecurityViewBuilder;
import com.ecotwins.demo.view.IntegrationViewJsonCodec;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SecurityRedactionTest {

    private static final java.util.Set<String> FORBIDDEN = java.util.Set.of(
            "secret", "payload", "signature", "ciphertext", "credential", "privatekey", "wrappedkey", "description");

    @Test
    void noForbiddenFieldsInStatusViewOrJson() {
        LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
        // event with sensitive-looking reason content; sanitizer cleans
        SecurityEventView ev = new SecurityEventView("E1", SecurityEventType.INTEGRITY_CHECK, Instant.parse("2026-01-01T08:00:00Z"), T,
                "A", "S", VerificationOutcome.REJECTED, null, true);
        SecurityStatusView view = new SecurityViewBuilder().build(T, List.of(ev));
        String json = view.toString();
        String lower = json.toLowerCase();
        for (String f : FORBIDDEN) {
            assertFalse(lower.contains(f), "forbidden in view: " + f);
        }
        // JSON via integrated view
        InMemorySecurityViewSource sec = new InMemorySecurityViewSource();
        sec.addEvent(ev);
        IntegrationViewService svc = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(), sec, null);
        String viewJson = new IntegrationViewJsonCodec().encode(svc.snapshot(DemoTestFixtures.scenarioRun("R", "S", RunStatus.RUNNING), T)).toLowerCase();
        for (String f : FORBIDDEN) {
            assertFalse(viewJson.contains(f), "forbidden in JSON: " + f);
        }
    }

    @Test
    void sanitizerRemovesSensitiveReason() {
        SecurityEventSanitizer s = new SecurityEventSanitizer();
        SecurityEventView ev = new SecurityEventView("E1", SecurityEventType.SIGNAL_COMMAND_VERIFICATION, Instant.parse("2026-01-01T08:00:00Z"),
                null, "A", "S", VerificationOutcome.REJECTED, "wrong signature bytes=abc signature=xyz", false);
        SecurityEventView clean = s.sanitize(ev);
        assertNotNull(clean);
        assertFalse(clean.reason() != null && clean.reason().toLowerCase().contains("xyz"));
    }
}
