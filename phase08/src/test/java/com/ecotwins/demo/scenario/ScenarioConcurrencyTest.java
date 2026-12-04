package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.ScenarioRun;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioConcurrencyTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    private ScenarioRunService service(InMemoryScenarioRunStore store) {
        return new ScenarioRunService(store, new StandardScenarioCatalog(), new InMemoryIntegrationAuditPort());
    }

    @Test
    void secondStartRejectedWhileRunningOrPaused() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = service(store);
        ScenarioRun run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        assertThrows(ScenarioException.class, () -> svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R));
        svc.pause(run.runId(), T, R);
        assertThrows(ScenarioException.class, () -> svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R));
    }

    @Test
    void allowedAfterAbort() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = service(store);
        ScenarioRun run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        svc.abort(run.runId(), "stop", T, R);
        ScenarioRun second = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        assertNotEquals(run.runId(), second.runId());
    }
}
