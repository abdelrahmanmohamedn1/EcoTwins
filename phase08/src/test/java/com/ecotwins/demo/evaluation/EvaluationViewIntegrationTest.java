package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.scenario.StandardScenarioCatalog;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EvaluationViewIntegrationTest {

    @Test
    void integratedViewExposesSnapshotWithoutChangingMetricValues() {
        // evaluation result is independent; integrated view snapshot does not alter evaluation metrics
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryEvaluationReportStore store = new InMemoryEvaluationReportStore();
        EvaluationService svc = new EvaluationService(store, catalog, new InMemoryIntegrationAuditPort());
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime to = from.plusHours(1);
        var run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);
        var report = svc.evaluate(run, from, to, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), to, DemoTestFixtures.real());
        var metricsBefore = report.metrics();

        IntegrationViewService viewService = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(), new InMemorySecurityViewSource(), null);
        viewService.snapshot(run, to);

        // evaluation metrics unchanged
        assertEquals(metricsBefore, store.find(report.reportId()).orElseThrow().metrics());
    }
}
