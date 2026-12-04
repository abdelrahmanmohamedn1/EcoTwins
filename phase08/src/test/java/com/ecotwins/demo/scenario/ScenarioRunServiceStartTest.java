package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.model.ScenarioStage;
import com.ecotwins.demo.config.DemoDefaults;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioRunServiceStartTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    private ScenarioRunService service(InMemoryScenarioRunStore store) {
        return new ScenarioRunService(store, new StandardScenarioCatalog(), new InMemoryIntegrationAuditPort());
    }

    @Test
    void startCreatesRunningRunAtIndexZero() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRun run = service(store).start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        assertEquals(RunStatus.RUNNING, run.status());
        assertEquals(0, run.nextEventIndex());
        assertTrue(run.completedStages().contains(ScenarioStage.SETUP));
        assertTrue(run.runId().startsWith("RUN-" + com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID + "-"));
        assertTrue(store.find(run.runId()).isPresent());
    }

    @Test
    void startCopiesConfiguration() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRun run = service(store).start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        assertFalse(run.configuration().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> run.configuration().put("x", "y"));
    }

    @Test
    void unknownScenarioRejected() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        assertThrows(ScenarioException.class, () -> service(store).start("NOPE", T, R));
        assertTrue(store.all().isEmpty());
    }

    @Test
    void marksSetupAndAudits() {
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = new ScenarioRunService(store, new StandardScenarioCatalog(), audit);
        ScenarioRun run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        assertTrue(run.completedStages().contains(ScenarioStage.SETUP));
        assertEquals(1, audit.readAll().size());
    }
}
