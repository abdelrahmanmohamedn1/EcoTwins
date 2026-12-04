package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioEventType;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.model.ScenarioStage;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioFailureTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    @Test
    void failingStageProducesIncompleteWithReasonNoFabricatedSuccess() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        ScenarioRunService runService = new ScenarioRunService(store, catalog, audit);
        FakeScenarioActionPort fake = new FakeScenarioActionPort();
        fake.failOn(ScenarioEventType.RUN_FORECAST); // fail at FORECAST stage

        ScenarioRun run = runService.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        ScenarioRun current = run;
        while (!current.isTerminal()) {
            current = runService.step(current.runId(), fake, current.lastSimulatedAt().plusMinutes(1), R);
        }

        assertEquals(RunStatus.INCOMPLETE, current.status());
        assertFalse(current.isComplete());
        assertFalse(current.failureReasons().isEmpty());
        // prior stages preserved
        assertTrue(current.completedStages().contains(ScenarioStage.TRAFFIC));
        assertTrue(current.completedStages().contains(ScenarioStage.EMISSIONS));
        // not completed
        assertFalse(current.completedStages().contains(ScenarioStage.EVALUATION));
    }
}
