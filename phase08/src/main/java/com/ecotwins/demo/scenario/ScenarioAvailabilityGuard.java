package com.ecotwins.demo.scenario;

import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioStage;

/**
 * Rejects empty/unknown scenarios, missing stages and missing prior-phase
 * actions with {@link ScenarioException}. No run is created after validation
 * failure (callers invoke this before creating runs).
 */
public final class ScenarioAvailabilityGuard {

    private final ScenarioCatalog catalog;

    public ScenarioAvailabilityGuard(ScenarioCatalog catalog) {
        this.catalog = catalog;
    }

    public ScenarioDefinition requireKnownScenario(String scenarioId) {
        if (scenarioId == null || scenarioId.isBlank()) {
            throw new ScenarioException("scenario id must be nonblank");
        }
        return catalog.find(scenarioId)
                .orElseThrow(() -> new ScenarioException("unknown scenario: " + scenarioId));
    }

    public void requireNoEmptyScenarios() {
        if (catalog.all().isEmpty()) {
            throw new ScenarioException("no scenarios available");
        }
    }

    public void requireStage(ScenarioDefinition definition, ScenarioStage stage) {
        if (!definition.requiredStages().contains(stage)) {
            throw new ScenarioException("scenario " + definition.scenarioId() + " missing required stage " + stage);
        }
    }

    public void requireAction(ScenarioActionPort port) {
        if (port == null) {
            throw new ScenarioException("missing prior-phase action port");
        }
    }

    public void validate(ScenarioDefinition definition) {
        new ScenarioDefinitionValidator().validate(definition);
    }
}
