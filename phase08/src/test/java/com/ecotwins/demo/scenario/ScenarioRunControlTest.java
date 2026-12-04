package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioRun;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioRunControlTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    private ScenarioRunService service(InMemoryScenarioRunStore store) {
        return new ScenarioRunService(store, new StandardScenarioCatalog(), new InMemoryIntegrationAuditPort());
    }

    @Test
    void pauseResume() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = service(store);
        ScenarioRun run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        ScenarioRun paused = svc.pause(run.runId(), T, R);
        assertEquals(RunStatus.PAUSED, paused.status());
        ScenarioRun resumed = svc.resume(run.runId(), T, R);
        assertEquals(RunStatus.RUNNING, resumed.status());
    }

    @Test
    void noEventExecutionWhilePaused() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = service(store);
        ScenarioRun run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        svc.pause(run.runId(), T, R);
        var fake = new com.ecotwins.demo.support.FakeScenarioActionPort();
        assertThrows(ScenarioException.class, () -> svc.step(run.runId(), fake, T, R));
        assertEquals(0, fake.calls());
    }

    @Test
    void abortTerminalProtection() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = service(store);
        ScenarioRun run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        ScenarioRun aborted = svc.abort(run.runId(), "stop", T, R);
        assertEquals(RunStatus.ABORTED, aborted.status());
        assertThrows(ScenarioException.class, () -> svc.abort(run.runId(), "again", T, R));
        assertThrows(ScenarioException.class, () -> svc.pause(run.runId(), T, R));
        assertThrows(ScenarioException.class, () -> svc.resume(run.runId(), T, R));
        assertThrows(ScenarioException.class, () -> svc.step(run.runId(), new com.ecotwins.demo.support.FakeScenarioActionPort(), T, R));
    }
}
