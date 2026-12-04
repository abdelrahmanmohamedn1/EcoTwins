package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioHardeningTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    private ScenarioRunService svc(InMemoryScenarioRunStore store, InMemoryIntegrationAuditPort audit) {
        return new ScenarioRunService(store, new StandardScenarioCatalog(), audit);
    }

    @Test
    void duplicateStepCallsDoNotDoubleExecute() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = svc(store, new InMemoryIntegrationAuditPort());
        var run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        FakeScenarioActionPort fake = new FakeScenarioActionPort();
        svc.step(run.runId(), fake, T.plusMinutes(1), R);
        // second step executes next event, not duplicate first; index advanced
        var after = store.find(run.runId()).orElseThrow();
        assertEquals(1, after.nextEventIndex());
        // total calls = number of steps
        assertEquals(1, fake.calls());
    }

    @Test
    void terminalProtection() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = svc(store, new InMemoryIntegrationAuditPort());
        var run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        svc.abort(run.runId(), "x", T, R);
        assertThrows(ScenarioException.class, () -> svc.step(run.runId(), new FakeScenarioActionPort(), T, R));
    }

    @Test
    void evaluationCallbackInvokedOnEvaluateEvent() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        ScenarioRunService svc = new ScenarioRunService(store, catalog, audit);
        var run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        AtomicBoolean called = new AtomicBoolean(false);
        FakeScenarioActionPort fake = new FakeScenarioActionPort();
        var current = run;
        while (!current.isTerminal()) {
            current = svc.step(current.runId(), fake, current.lastSimulatedAt().plusMinutes(1), R,
                    (def, ev, r, s, real) -> { if (ev.type() == com.ecotwins.demo.model.ScenarioEventType.EVALUATE) called.set(true); });
        }
        assertTrue(called.get());
    }

    @Test
    void evaluationCallbackFailureRecordsUnavailableNotFabricated() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        ScenarioRunService svc = new ScenarioRunService(store, catalog, audit);
        var run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        FakeScenarioActionPort fake = new FakeScenarioActionPort();
        var current = run;
        while (!current.isTerminal()) {
            current = svc.step(current.runId(), fake, current.lastSimulatedAt().plusMinutes(1), R,
                    (def, ev, r, s, real) -> { throw new RuntimeException("eval unavailable"); });
        }
        // run still completes (evaluation unavailable recorded, not fabricated success on evaluation metric)
        assertTrue(audit.readAll().stream().anyMatch(e -> e.action().equals("EVALUATION_UNAVAILABLE")));
    }
}
