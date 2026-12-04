package com.ecotwins.demo.audit;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RunTraceServiceTest {

    private IntegrationAuditEvent ev(String id, String cause) {
        return new IntegrationAuditEvent(id, "RUN-1", AuditCategory.STAGE, LocalDateTime.of(2026, 1, 1, 8, 0),
                Instant.parse("2026-01-01T08:00:00Z"), "a", "X", null, "OK", null, cause);
    }

    @Test
    void completeWhenChainIntact() {
        RunTraceService s = new RunTraceService();
        AuditTrace t = s.assemble("RUN-1", List.of(ev("AUD-RUN-1-000001", null), ev("AUD-RUN-1-000002", "AUD-RUN-1-000001")));
        assertTrue(t.complete());
        assertTrue(t.causationLinks().containsKey("AUD-RUN-1-000001"));
    }

    @Test
    void missingLinkDetected() {
        RunTraceService s = new RunTraceService();
        AuditTrace t = s.assemble("RUN-1", List.of(ev("AUD-RUN-1-000002", "AUD-RUN-1-000999"))); // dangling cause
        assertFalse(t.complete());
    }
}
