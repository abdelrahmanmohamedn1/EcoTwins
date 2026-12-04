package com.ecotwins.demo.scenario;

import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioStage;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioProgressTest {

    private final StandardScenarioCatalog catalog = new StandardScenarioCatalog();
    private final ScenarioProgress progress = new ScenarioProgress();

    @Test
    void progressAfterEachEventAndTerminal() {
        ScenarioDefinition def = catalog.require(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID);
        var run = DemoTestFixtures.scenarioRun("R", def.scenarioId(), RunStatus.RUNNING);
        // initially only SETUP
        double pct = progress.completionPercentage(run, def);
        assertTrue(pct < 100.0);
        assertEquals(ScenarioStage.TRAFFIC, progress.nextStage(run, def));
        assertFalse(progress.remainingStages(run, def).isEmpty());
        // complete
        var complete = run.withStatus(RunStatus.COMPLETED, run.lastSimulatedAt(), run.lastRealAt());
        assertEquals(100.0, progress.completionPercentage(complete, def));
        assertNull(progress.nextStage(complete, def));
    }
}
