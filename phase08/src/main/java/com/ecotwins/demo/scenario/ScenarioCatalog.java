package com.ecotwins.demo.scenario;

import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.ScenarioDefinition;

import java.util.List;
import java.util.Optional;

/** Scenario catalog. */
public interface ScenarioCatalog {

    List<ScenarioDefinition> all();

    Optional<ScenarioDefinition> find(String scenarioId);

    default ScenarioDefinition require(String scenarioId) {
        if (scenarioId == null || scenarioId.isBlank()) {
            throw new ScenarioException("scenarioId must be nonblank");
        }
        return find(scenarioId).orElseThrow(() -> new ScenarioException("unknown scenario: " + scenarioId));
    }
}
