package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ResetAuditTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    @Test
    void resetPreservesPreviousAuditCreatesNewTraceNotOverwrite() {
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = new ScenarioRunService(store, new StandardScenarioCatalog(), audit);
        var old = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        svc.step(old.runId(), new com.ecotwins.demo.support.FakeScenarioActionPort(), T.plusMinutes(1), R);
        int before = audit.readAll().size();

        var fresh = svc.reset(old.runId(), T, R);
        assertTrue(audit.readAll().size() > before);
        // old run events still present
        assertTrue(audit.readAll().stream().anyMatch(e -> e.runId().equals(old.runId())));
        // new trace separate
        AuditTrace oldTrace = new RunTraceService().build(old.runId(), audit);
        AuditTrace newTrace = new RunTraceService().build(fresh.runId(), audit);
        assertFalse(oldTrace.events().isEmpty());
        assertFalse(newTrace.events().isEmpty());
        assertNotEquals(old.runId(), fresh.runId());
    }
}
