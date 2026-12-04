package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.scenario.StandardScenarioCatalog;
import com.ecotwins.demo.source.InMemoryBaselineMetricSource;
import com.ecotwins.demo.source.InMemoryScenarioMetricSource;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EvaluationReportCompletenessTest {

    @Test
    void scenarioBaselineRangeAssumptionsMethodsUnitsSimulationConclusion() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime to = from.plusHours(1);
        var run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);
        EvaluationService svc = new EvaluationService(new InMemoryEvaluationReportStore(), catalog, new InMemoryIntegrationAuditPort());
        var report = svc.evaluate(run, from, to, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), to, DemoTestFixtures.real());

        assertEquals(run.scenarioId(), report.scenarioId());
        assertEquals(DemoDefaults.BASELINE_PLAN_ID, report.baselinePlanId());
        assertEquals(from, report.from());
        assertEquals(to, report.to());
        assertFalse(report.assumptions().isEmpty());
        assertNotNull(report.calculationMethodVersion());
        assertTrue(report.simulationBased());
        assertNotNull(report.conclusion());
        assertTrue(report.reportId().startsWith("EVAL-" + run.runId() + "-"));
        // exact metric keys + display names + units for available... unavailable still has key+display
        for (String key : EvaluationMetricKeys.keys()) {
            var m = report.metrics().stream().filter(x -> x.metricKey().equals(key)).findFirst();
            assertTrue(m.isPresent(), "metric present: " + key);
            assertEquals(EvaluationMetricKeys.displayName(key), m.get().displayName());
        }
    }
}
