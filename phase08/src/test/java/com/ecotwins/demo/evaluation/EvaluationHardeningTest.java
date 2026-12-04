package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.scenario.StandardScenarioCatalog;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EvaluationHardeningTest {

    private static final LocalDateTime FROM = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final LocalDateTime TO = FROM.plusHours(1);

    @Test
    void repeatedEvaluationIncompleteUnavailableBaselineChangedInputStoreFailure() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryEvaluationReportStore store = new InMemoryEvaluationReportStore();
        EvaluationService svc = new EvaluationService(store, catalog, new InMemoryIntegrationAuditPort());
        var run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.INCOMPLETE);

        // unavailable baseline
        var r1 = svc.evaluate(run, FROM, TO, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real());
        assertNotNull(r1);
        // repeated evaluation -> new sequence, no loss
        var r2 = svc.evaluate(run, FROM, TO, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real());
        assertNotEquals(r1.reportId(), r2.reportId());
        assertEquals(2, store.all().size());
        // incomplete run allowed
        assertEquals(RunStatus.INCOMPLETE, run.status());
        // conclusion honest when nothing available
        assertEquals(EvaluationConclusion.UNAVAILABLE, r1.conclusion());
    }

    @Test
    void reportStoreFailureReturnsInMemoryResult() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        EvaluationReportStore failingStore = new EvaluationReportStore() {
            @Override public void save(EvaluationReport report) { throw new RuntimeException("store down"); }
            @Override public java.util.Optional<EvaluationReport> find(String reportId) { return java.util.Optional.empty(); }
            @Override public java.util.List<EvaluationReport> all() { return java.util.List.of(); }
        };
        EvaluationService svc = new EvaluationService(failingStore, catalog, new InMemoryIntegrationAuditPort());
        var run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);
        var report = svc.evaluate(run, FROM, TO, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), TO, DemoTestFixtures.real());
        assertNotNull(report); // in-memory result not lost
        assertFalse(report.warnings().isEmpty());
    }
}
