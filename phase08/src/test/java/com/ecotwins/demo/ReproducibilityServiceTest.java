package com.ecotwins.demo;

import com.ecotwins.demo.evaluation.EvaluationReport;
import com.ecotwins.demo.model.*;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReproducibilityServiceTest {

    private final ReproducibilityService repro = new ReproducibilityService();
    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void identicalProducesNoDifferences() {
        IntegratedView v = view();
        assertTrue(repro.compareViews(v, v).isEmpty());
        EvaluationReport r = DemoTestFixtures.evaluationReport("EVAL-1", "RUN-1");
        assertTrue(repro.compareReports(r, r).isEmpty());
    }

    @Test
    void changedMetricsAndViewsReportedPrecisely() {
        EvaluationReport a = DemoTestFixtures.evaluationReport("EVAL-1", "RUN-1");
        // different conclusion
        EvaluationReport b = new EvaluationReport(a.reportId(), a.runId(), a.scenarioId(), a.baselinePlanId(), a.from(), a.to(),
                a.metrics(), com.ecotwins.demo.evaluation.EvaluationConclusion.REGRESSION, a.assumptions(), a.warnings(),
                a.calculationMethodVersion(), a.simulationBased(), a.generatedAt());
        List<String> diffs = repro.compareReports(a, b);
        assertFalse(diffs.isEmpty());
        assertTrue(diffs.stream().anyMatch(d -> d.contains("conclusion")));
    }

    private IntegratedView view() {
        IntegrationViewService svc = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(),
                new InMemorySecurityViewSource(), null);
        return svc.snapshot(DemoTestFixtures.scenarioRun("R", "S", RunStatus.RUNNING), T);
    }
}
