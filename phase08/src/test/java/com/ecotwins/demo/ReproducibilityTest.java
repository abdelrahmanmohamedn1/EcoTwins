package com.ecotwins.demo;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.evaluation.*;
import com.ecotwins.demo.model.*;
import com.ecotwins.demo.scenario.*;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReproducibilityTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    record RunResult(IntegratedView view, EvaluationReport eval, List<String> auditActions) {}

    private RunResult runOnce() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        ScenarioRunService runService = new ScenarioRunService(store, catalog, audit);
        FakeScenarioActionPort fake = new FakeScenarioActionPort();
        EndToEndScenarioService e2e = new EndToEndScenarioService(runService, fake);

        InMemoryTwinViewSource twin = new InMemoryTwinViewSource();
        twin.setTrafficAvailable(com.ecotwins.demo.support.DemoTestFixtures.trafficView(T));
        twin.setEmissionsAvailable(com.ecotwins.demo.support.DemoTestFixtures.emissionView(T));
        InMemoryForecastViewSource fc = new InMemoryForecastViewSource();
        fc.setForecastAvailable(com.ecotwins.demo.support.DemoTestFixtures.forecastView(T));
        IntegrationViewService viewService = new IntegrationViewService(twin, fc, new InMemoryControlViewSource(),
                new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(), new InMemorySecurityViewSource(), null);

        ScenarioRun run = e2e.runToCompletion(DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        IntegratedView view = viewService.snapshot(run, T.plusMinutes(100));

        EvaluationService evalService = new EvaluationService(new InMemoryEvaluationReportStore(), catalog, audit);
        LocalDateTime to = T.plusHours(1);
        EvaluationReport eval = evalService.evaluate(run, T, to, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), to, R);

        List<String> actions = new ArrayList<>();
        for (var e : audit.readAll()) {
            if (e.runId().equals(run.runId())) actions.add(e.action());
        }
        // normalize run id out of actions list already; audit actions sequence
        return new RunResult(view, eval, actions);
    }

    @Test
    void identicalScenariosFreshStoresFixedClocksCompareEqual() {
        RunResult a = runOnce();
        RunResult b = runOnce();
        ReproducibilityService repro = new ReproducibilityService();
        // compare views ignoring run ids + real timestamps
        assertTrue(repro.compareViews(a.view(), b.view()).isEmpty(), repro.compareViews(a.view(), b.view()).toString());
        assertTrue(repro.compareReports(a.eval(), b.eval()).isEmpty(), repro.compareReports(a.eval(), b.eval()).toString());
        // audit action sequence: actions recorded; stage outcomes equal (ignore run ids)
        assertEquals(stripRunIds(a.auditActions(), a), stripRunIds(b.auditActions(), b));
    }

    private List<String> stripRunIds(List<String> actions, RunResult r) {
        // actions are just verbs; order preserved
        return actions;
    }
}
