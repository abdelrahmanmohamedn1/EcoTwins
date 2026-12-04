package com.ecotwins.demo.integration;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;
import com.ecotwins.security.domain.AuditRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class Phase02SecurityEventAdapterTest {

    private final Phase02SecurityEventAdapter adapter = new Phase02SecurityEventAdapter();
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    @Test
    void mapsEventTypesAndOutcomesWithoutChangingPassReject() {
        assertEquals(VerificationOutcome.PASSED, adapter.map(rec("MESSAGE_ACCEPTED", "ACCEPTED")).outcome());
        assertEquals(VerificationOutcome.REJECTED, adapter.map(rec("MESSAGE_REJECTED", "REJECTED")).outcome());
        assertEquals(SecurityEventType.INTEGRITY_CHECK, adapter.map(rec("INTEGRITY_REJECTED", "REJECTED")).type());
        assertEquals(SecurityEventType.REPLAY_CHECK, adapter.map(rec("REPLAY_REJECTED", "REJECTED")).type());
        assertEquals(SecurityEventType.ADMIN_DECISION_VERIFICATION, adapter.map(rec("DECISION_ACCEPTED", "ACCEPTED")).type());
        assertEquals(SecurityEventType.ADMIN_DECISION_VERIFICATION, adapter.map(rec("DECISION_REJECTED", "REJECTED")).type());
        assertEquals(SecurityEventType.SIGNAL_COMMAND_VERIFICATION, adapter.map(rec("SIGNAL_COMMAND_REJECTED", "REJECTED")).type());
    }

    @Test
    void sensitiveDetailsNotExposed() {
        AuditRecord rec = new AuditRecord("E1", R, "MESSAGE_REJECTED", "A", "S", "REJECTED",
                Map.of("reason", "bad signature", "signature", "XYZSECRET", "payload", "abc", "privateKey", "k"));
        SecurityEventView v = adapter.map(rec);
        String s = v.toString().toLowerCase();
        assertFalse(s.contains("xyzsecret"));
        assertFalse(s.contains("privatekey"));
        assertFalse(s.contains("payload"));
        // sender authenticity separate; no incident confirmation
    }

    @Test
    void mapAll() {
        assertEquals(2, adapter.mapAll(List.of(rec("MESSAGE_ACCEPTED", "ACCEPTED"), rec("MESSAGE_REJECTED", "REJECTED"))).size());
    }

    private AuditRecord rec(String type, String outcome) {
        return new AuditRecord("E" + type, R, type, "ACTOR", "SUBJECT", outcome, Map.of("reason", "test"));
    }
}
