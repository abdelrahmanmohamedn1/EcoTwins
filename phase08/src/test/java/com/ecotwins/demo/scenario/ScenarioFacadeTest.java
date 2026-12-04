package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioFacadeTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    private ScenarioFacade facade(FakeScenarioActionPort fake) {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        ScenarioRunService runService = new ScenarioRunService(store, catalog, audit);
        EndToEndScenarioService e2e = new EndToEndScenarioService(runService, fake);
        IntegrationViewService viewService = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(),
                new InMemorySecurityViewSource(), null);
        return new ScenarioFacade(runService, catalog, e2e, fake, viewService);
    }

    @Test
    void scenariosStartStepRunToCompletionPauseResumeResetView() {
        FakeScenarioActionPort fake = new FakeScenarioActionPort();
        ScenarioFacade f = facade(fake);
        assertFalse(f.scenarios().isEmpty());

        var run = f.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        assertEquals(RunStatus.RUNNING, run.status());

        var paused = f.pause(run.runId(), T, R);
        assertEquals(RunStatus.PAUSED, paused.status());
        var resumed = f.resume(run.runId(), T, R);
        assertEquals(RunStatus.RUNNING, resumed.status());

        var stepped = f.step(run.runId(), T.plusMinutes(1), R);
        assertEquals(1, stepped.nextEventIndex());

        var resetRun = f.reset(run.runId(), T, R);
        assertEquals(RunStatus.RUNNING, resetRun.status());
        assertTrue(f.run(run.runId()).isPresent());

        var view = f.view(resetRun.runId(), T);
        assertEquals(resetRun.runId(), view.runId());
    }

    @Test
    void runToCompletionThroughFacade() {
        FakeScenarioActionPort fake = new FakeScenarioActionPort();
        ScenarioFacade f = facade(fake);
        var run = f.runToCompletion(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        assertEquals(RunStatus.COMPLETED, run.status());
    }
}
