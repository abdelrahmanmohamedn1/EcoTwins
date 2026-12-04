package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.scenario.StandardScenarioCatalog;
import com.ecotwins.demo.source.InMemoryBaselineMetricSource;
import com.ecotwins.demo.source.InMemoryScenarioMetricSource;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EvaluationFacadeTest {

    @Test
    void evaluateReportReportsReportJsonNoMutation() {
        InMemoryEvaluationReportStore store = new InMemoryEvaluationReportStore();
        EvaluationFacade facade = new EvaluationFacade(store, new StandardScenarioCatalog(), new InMemoryIntegrationAuditPort());
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime to = from.plusHours(1);
        var run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);

        var report = facade.evaluate(run, from, to, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), to, DemoTestFixtures.real());
        assertTrue(facade.report(report.reportId()).isPresent());
        assertEquals(1, facade.reports().size());
        String json = facade.reportJson(report.reportId());
        assertTrue(json.contains(report.reportId()));
        assertTrue(new EvaluationReportJsonCodec().decode(json).reportId().equals(report.reportId()));
    }
}
