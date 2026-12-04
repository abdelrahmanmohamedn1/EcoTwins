package com.ecotwins.demo.audit;

import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.scenario.*;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AuditCompletenessTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    @Test
    void scenarioStartStageFailureAbortProduceOneTraceableRecordEach() {
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = new ScenarioRunService(store, new StandardScenarioCatalog(), audit);
        String scenarioId = com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID;
        var run = svc.start(scenarioId, T, R);
        svc.step(run.runId(), new FakeScenarioActionPort(), T.plusMinutes(1), R);
        svc.abort(run.runId(), "stop", T.plusMinutes(2), R);

        var events = audit.readAll();
        // scenario start
        assertTrue(events.stream().anyMatch(e -> e.category() == AuditCategory.SCENARIO && e.action().equals("START")));
        // stage
        assertTrue(events.stream().anyMatch(e -> e.category() == AuditCategory.STAGE && e.action().equals("STAGE_COMPLETED")));
        // abort
        assertTrue(events.stream().anyMatch(e -> e.action().equals("ABORT")));
        // unique ids
        long ids = events.stream().map(IntegrationAuditEvent::eventId).distinct().count();
        assertEquals(events.size(), ids);
        // id format
        assertTrue(events.get(0).eventId().matches("AUD-.*-\\d{6}"));
    }

    @Test
    void failureProducesRecord() {
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = new ScenarioRunService(store, new StandardScenarioCatalog(), audit);
        var run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        FakeScenarioActionPort failing = new FakeScenarioActionPort();
        failing.failOnEventIndex(0);
        svc.step(run.runId(), failing, T.plusMinutes(1), R);
        assertTrue(audit.readAll().stream().anyMatch(e -> e.category() == AuditCategory.FAILURE));
    }
}
