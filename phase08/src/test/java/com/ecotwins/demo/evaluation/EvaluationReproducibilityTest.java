package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.scenario.StandardScenarioCatalog;
import com.ecotwins.demo.source.InMemoryBaselineMetricSource;
import com.ecotwins.demo.source.InMemoryScenarioMetricSource;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EvaluationReproducibilityTest {

    @Test
    void sameFixtureTwiceIdenticalWithinRounding() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime to = from.plusHours(1);
        ScenarioRun run = DemoTestFixtures.scenarioRun("RUN-1", com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, RunStatus.COMPLETED);

        EvaluationReport a = eval(catalog, run, from, to);
        EvaluationReport b = eval(catalog, run, from, to);

        assertEquals(a.metrics(), b.metrics());
        assertEquals(a.conclusion(), b.conclusion());
    }

    private EvaluationReport eval(StandardScenarioCatalog catalog, ScenarioRun run, LocalDateTime from, LocalDateTime to) {
        EvaluationService svc = new EvaluationService(new InMemoryEvaluationReportStore(), catalog, new InMemoryIntegrationAuditPort());
        InMemoryBaselineMetricSource baseline = new InMemoryBaselineMetricSource();
        baseline.setBaseline(Map.of("average_speed_kph", DemoTestFixtures.metric("average_speed_kph", 40, ImprovementDirection.HIGHER_IS_BETTER)));
        InMemoryScenarioMetricSource scenario = new InMemoryScenarioMetricSource();
        scenario.setMetrics(Map.of("average_speed_kph", DemoTestFixtures.metric("average_speed_kph", 45, ImprovementDirection.HIGHER_IS_BETTER)));
        return svc.evaluate(run, from, to, baseline, scenario, to, com.ecotwins.demo.support.DemoTestFixtures.real());
    }
}
