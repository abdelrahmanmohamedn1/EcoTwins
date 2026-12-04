package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioRun;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioResetTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    @Test
    void resetAbortsOldCreatesFreshPreservesAudit() {
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = new ScenarioRunService(store, new StandardScenarioCatalog(), audit);
        ScenarioRun old = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        // step once to add history
        svc.step(old.runId(), new com.ecotwins.demo.support.FakeScenarioActionPort(), T, R);
        int auditBefore = audit.readAll().size();

        ScenarioRun fresh = svc.reset(old.runId(), T, R);
        assertEquals(RunStatus.ABORTED, store.find(old.runId()).orElseThrow().status());
        assertEquals(RunStatus.RUNNING, fresh.status());
        assertEquals(old.scenarioId(), fresh.scenarioId());
        assertNotEquals(old.runId(), fresh.runId());
        assertEquals(0, fresh.nextEventIndex());
        assertTrue(fresh.warnings().isEmpty());
        // old audit preserved
        assertTrue(audit.readAll().size() > auditBefore);
        assertTrue(audit.readAll().stream().anyMatch(e -> e.runId().equals(old.runId())));
    }
}
