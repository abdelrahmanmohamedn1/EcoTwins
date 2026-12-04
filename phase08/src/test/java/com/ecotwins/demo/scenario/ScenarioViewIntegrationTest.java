package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.IntegratedView;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioViewIntegrationTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    @Test
    void runIdentityStatusWarningsInViewNoInventedStage() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService runService = new ScenarioRunService(store, catalog, new InMemoryIntegrationAuditPort());
        IntegrationViewService viewService = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(),
                new InMemorySecurityViewSource(), null);

        ScenarioRun run = runService.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R).withWarning("w");
        IntegratedView view = viewService.snapshot(run, T);

        assertEquals(run.runId(), view.runId());
        assertEquals(run.scenarioId(), view.scenarioId());
        assertEquals(RunStatus.RUNNING, view.runStatus());
        assertTrue(view.warnings().contains("w"));
        // no stage result invented when source empty
        assertFalse(view.traffic().isAvailable());
        assertFalse(view.activeEmergencies().value() != null && !view.activeEmergencies().value().isEmpty());
    }
}
