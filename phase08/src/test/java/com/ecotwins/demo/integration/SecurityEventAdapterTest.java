package com.ecotwins.demo.integration;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.security.VerificationOutcome;
import com.ecotwins.security.domain.AuditRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SecurityEventAdapterTest {

    private final Phase02SecurityEventAdapter adapter = new Phase02SecurityEventAdapter();

    @Test
    void phase02AuditRecordsMapWithoutChangingPassReject() {
        Instant r = Instant.parse("2026-01-01T08:00:00Z");
        var passed = adapter.map(new AuditRecord("E1", r, "MESSAGE_ACCEPTED", "A", "S", "ACCEPTED", Map.of()));
        var rejected = adapter.map(new AuditRecord("E2", r, "MESSAGE_REJECTED", "A", "S", "REJECTED", Map.of()));
        assertEquals(VerificationOutcome.PASSED, passed.outcome());
        assertEquals(VerificationOutcome.REJECTED, rejected.outcome());
    }
}
