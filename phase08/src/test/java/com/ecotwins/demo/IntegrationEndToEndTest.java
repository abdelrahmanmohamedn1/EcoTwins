package com.ecotwins.demo;

import com.ecotwins.demo.audit.*;
import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.evaluation.*;
import com.ecotwins.demo.model.*;
import com.ecotwins.demo.scenario.*;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import com.ecotwins.demo.view.IntegrationViewJsonCodec;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class IntegrationEndToEndTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    @Test
    void scnEvaluationEndToEnd() {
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
        InMemorySecurityViewSource sec = new InMemorySecurityViewSource();
        sec.addEvent(new SecurityEventView("SE1", SecurityEventType.SENDER_AUTHENTICATION, R, T, "DEMO-FEED", null, VerificationOutcome.PASSED, null, false));
        IntegrationViewService viewService = new IntegrationViewService(twin, fc, new InMemoryControlViewSource(),
                new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(), sec, null);

        ScenarioRun run = e2e.runToCompletion(DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        assertEquals(RunStatus.COMPLETED, run.status());
        // every stage
        for (ScenarioStage s : new ScenarioDefinitionValidator().requiredStages(catalog.require(DemoDefaults.DEFAULT_SCENARIO_ID))) {
            assertTrue(run.completedStages().contains(s), "stage " + s);
        }

        IntegratedView view = viewService.snapshot(run, T);
        // integrated view sections present
        assertNotNull(view.traffic());
        assertNotNull(view.emissions());
        assertNotNull(view.forecast());
        assertNotNull(view.security());
        assertTrue(view.security().isAvailable());
        String json = new IntegrationViewJsonCodec().encode(view);
        assertTrue(json.contains("SIMULATED"));

        // evaluation report
        EvaluationService evalService = new EvaluationService(new InMemoryEvaluationReportStore(), catalog, audit);
        LocalDateTime to = T.plusHours(1);
        EvaluationReport report = evalService.evaluate(run, T, to, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), to, R);
        assertNotNull(report);
        assertTrue(report.simulationBased());

        // audit trace
        AuditTrace trace = new RunTraceService().build(run.runId(), audit);
        assertFalse(trace.events().isEmpty());
        // security section present + no sensitive
        assertFalse(json.toLowerCase().contains("signature"));
    }
}
