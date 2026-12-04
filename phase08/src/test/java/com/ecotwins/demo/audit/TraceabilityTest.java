package com.ecotwins.demo.audit;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TraceabilityTest {

    @Test
    void traceToRunAndAuditViaCausation() {
        String runId = "RUN-1";
        Instant r = Instant.parse("2026-01-01T08:00:00Z");
        LocalDateTime s = LocalDateTime.of(2026, 1, 1, 8, 0);
        InMemoryIntegrationAuditPort port = new InMemoryIntegrationAuditPort();
        port.record(new IntegrationAuditEvent("AUD-RUN-1-000001", runId, AuditCategory.SCENARIO, s, r, "scenario", "START", runId, "OK", null, null));
        port.record(new IntegrationAuditEvent("AUD-RUN-1-000002", runId, AuditCategory.STAGE, s, r, "scenario", "STAGE_COMPLETED", "TRAFFIC", "OK", null, "AUD-RUN-1-000001"));
        port.record(new IntegrationAuditEvent("AUD-RUN-1-000003", runId, AuditCategory.EVALUATION, s, r, "evaluation", "REPORT_GENERATED", "EVAL-RUN-1-1", "OK", null, "AUD-RUN-1-000002"));

        AuditTrace trace = new RunTraceService().build(runId, port);
        assertEquals(runId, trace.runId());
        assertEquals(3, trace.events().size());
        assertTrue(trace.causationLinks().get("AUD-RUN-1-000001").contains("AUD-RUN-1-000002"));
        assertTrue(trace.causationLinks().get("AUD-RUN-1-000002").contains("AUD-RUN-1-000003"));
        // evaluation traceable to run + events
        assertTrue(trace.events().stream().anyMatch(e -> e.action().equals("REPORT_GENERATED") && e.subjectId().equals("EVAL-RUN-1-1")));
    }
}
