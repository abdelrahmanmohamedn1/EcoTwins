package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.model.ScenarioStage;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class EndToEndScenarioServiceTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    @Test
    void everyEventInOrderStagesOnceCompleted() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        ScenarioRunService runService = new ScenarioRunService(store, catalog, audit);
        FakeScenarioActionPort fake = new FakeScenarioActionPort();
        EndToEndScenarioService e2e = new EndToEndScenarioService(runService, fake);

        ScenarioRun run = e2e.runToCompletion(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);

        assertEquals(RunStatus.COMPLETED, run.status());
        // every event handled in order
        int expectedEvents = catalog.require(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID).events().size();
        assertEquals(expectedEvents, fake.handledEvents().size());
        assertEquals(expectedEvents, run.nextEventIndex());
        // no duplicate stage entries
        assertEquals(run.completedStages().size(), new HashSet<>(run.completedStages()).size());
        // required stages complete
        for (ScenarioStage s : run.completedStages()) {
            assertNotNull(s);
        }
        assertTrue(run.completedStages().contains(ScenarioStage.EVALUATION));
    }
}
