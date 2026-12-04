package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.error.EvaluationException;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.scenario.StandardScenarioCatalog;
import com.ecotwins.demo.source.InMemoryBaselineMetricSource;
import com.ecotwins.demo.source.InMemoryScenarioMetricSource;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EvaluationServiceTest {

    private static final LocalDateTime FROM = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final LocalDateTime TO = FROM.plusHours(1);

    private EvaluationService svc(InMemoryEvaluationReportStore store, InMemoryIntegrationAuditPort audit) {
        return new EvaluationService(store, new StandardScenarioCatalog(), audit);
    }

    @Test
    void completedAndIncompleteAllowedOthersRejected() {
        InMemoryEvaluationReportStore store = new InMemoryEvaluationReportStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        EvaluationService svc = svc(store, audit);
        var completed = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);
        svc.evaluate(completed, FROM, TO, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real());
        var incomplete = DemoTestFixtures.scenarioRun("RUN-2", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.INCOMPLETE);
        svc.evaluate(incomplete, FROM, TO, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real());
        var running = DemoTestFixtures.scenarioRun("RUN-3", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.RUNNING);
        assertThrows(EvaluationException.class, () -> svc.evaluate(running, FROM, TO, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real()));
    }

    @Test
    void reportStoredAndAuditEmitted() {
        InMemoryEvaluationReportStore store = new InMemoryEvaluationReportStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        EvaluationService svc = svc(store, audit);
        var run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);
        var report = svc.evaluate(run, FROM, TO, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real());
        assertTrue(store.find(report.reportId()).isPresent());
        assertFalse(audit.readAll().isEmpty());
    }

    @Test
    void timeRangeValidation() {
        InMemoryEvaluationReportStore store = new InMemoryEvaluationReportStore();
        EvaluationService svc = svc(store, new InMemoryIntegrationAuditPort());
        var run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);
        assertThrows(EvaluationException.class, () -> svc.evaluate(run, TO, FROM, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real()));
        assertThrows(EvaluationException.class, () -> svc.evaluate(run, FROM, FROM, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real()));
        // exceeds max duration (24h)
        assertThrows(EvaluationException.class, () -> svc.evaluate(run, FROM, FROM.plusDays(2), new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real()));
    }

    @Test
    void noSourceMutation() {
        InMemoryEvaluationReportStore store = new InMemoryEvaluationReportStore();
        EvaluationService svc = svc(store, new InMemoryIntegrationAuditPort());
        var run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);
        InMemoryBaselineMetricSource baseline = new InMemoryBaselineMetricSource();
        InMemoryScenarioMetricSource scenario = new InMemoryScenarioMetricSource();
        svc.evaluate(run, FROM, TO, baseline, scenario, TO, DemoTestFixtures.real());
        // still empty; not mutated
        assertTrue(baseline.baselineMetrics("x", FROM, TO).orElseThrow().isEmpty());
        assertTrue(scenario.scenarioMetrics(run, FROM, TO).isEmpty());
    }
}
