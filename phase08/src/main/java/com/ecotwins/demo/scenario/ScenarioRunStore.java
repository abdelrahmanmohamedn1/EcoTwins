package com.ecotwins.demo.scenario;

import com.ecotwins.demo.model.ScenarioRun;

import java.util.List;
import java.util.Optional;

/** Scenario run persistence port. */
public interface ScenarioRunStore {

    void save(ScenarioRun run);

    Optional<ScenarioRun> find(String runId);

    List<ScenarioRun> all();

    Optional<ScenarioRun> activeRun();
}
