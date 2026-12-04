package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.scenario.StandardScenarioCatalog;
import com.ecotwins.demo.source.InMemoryBaselineMetricSource;
import com.ecotwins.demo.source.InMemoryScenarioMetricSource;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EmergencyMetricsTest {

    @Test
    void rescueTimeAndResolvedIncludedWhenAvailableAbsentHonestly() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime to = from.plusHours(1);
        var run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);

        // present
        EvaluationService svc = new EvaluationService(new InMemoryEvaluationReportStore(), catalog, new InMemoryIntegrationAuditPort());
        InMemoryScenarioMetricSource scenario = new InMemoryScenarioMetricSource();
        scenario.setMetrics(Map.of(
                EvaluationMetricKeys.RESCUE_TIME_SECONDS, DemoTestFixtures.metric(EvaluationMetricKeys.RESCUE_TIME_SECONDS, 300, ImprovementDirection.LOWER_IS_BETTER),
                EvaluationMetricKeys.RESOLVED_EMERGENCIES, DemoTestFixtures.metric(EvaluationMetricKeys.RESOLVED_EMERGENCIES, 2, ImprovementDirection.HIGHER_IS_BETTER)));
        InMemoryBaselineMetricSource baseline = new InMemoryBaselineMetricSource();
        baseline.setBaseline(Map.of(
                EvaluationMetricKeys.RESCUE_TIME_SECONDS, DemoTestFixtures.metric(EvaluationMetricKeys.RESCUE_TIME_SECONDS, 400, ImprovementDirection.LOWER_IS_BETTER),
                EvaluationMetricKeys.RESOLVED_EMERGENCIES, DemoTestFixtures.metric(EvaluationMetricKeys.RESOLVED_EMERGENCIES, 1, ImprovementDirection.HIGHER_IS_BETTER)));
        var report = svc.evaluate(run, from, to, baseline, scenario, to, DemoTestFixtures.real());
        assertTrue(report.metrics().stream().anyMatch(m -> m.metricKey().equals(EvaluationMetricKeys.RESCUE_TIME_SECONDS) && m.availability() == MetricAvailability.AVAILABLE));
        assertTrue(report.metrics().stream().anyMatch(m -> m.metricKey().equals(EvaluationMetricKeys.RESOLVED_EMERGENCIES) && m.availability() == MetricAvailability.AVAILABLE));

        // absent honestly
        EvaluationService svc2 = new EvaluationService(new InMemoryEvaluationReportStore(), catalog, new InMemoryIntegrationAuditPort());
        var report2 = svc2.evaluate(run, from, to, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), to, DemoTestFixtures.real());
        assertTrue(report2.metrics().stream().filter(m -> m.metricKey().equals(EvaluationMetricKeys.RESCUE_TIME_SECONDS)).findFirst().orElseThrow().availability() == MetricAvailability.UNAVAILABLE);
    }
}
