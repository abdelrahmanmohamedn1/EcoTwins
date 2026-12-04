package com.ecotwins.demo.scenario;

import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioRun;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Thread-safe in-memory {@link ScenarioRunStore}; insertion order; unique run ids. */
public final class InMemoryScenarioRunStore implements ScenarioRunStore {

    private final Map<String, ScenarioRun> runs = new LinkedHashMap<>();

    @Override
    public synchronized void save(ScenarioRun run) {
        Objects.requireNonNull(run, "run must not be null");
        // updating an existing run id is allowed (same run evolving); conflicting re-save rejected
        ScenarioRun existing = runs.get(run.runId());
        if (existing != null && !existing.equals(run)) {
            // allow normal forward transitions; reject identity collision on scenarioId change
            if (!existing.scenarioId().equals(run.scenarioId())) {
                throw new ScenarioException("conflicting scenario for run id: " + run.runId());
            }
        }
        runs.put(run.runId(), run);
    }

    /** Insert a brand-new run; reject duplicate ids. */
    public synchronized void insertNew(ScenarioRun run) {
        if (runs.containsKey(run.runId())) {
            throw new ScenarioException("duplicate run id: " + run.runId());
        }
        runs.put(run.runId(), run);
    }

    @Override
    public synchronized Optional<ScenarioRun> find(String runId) {
        return Optional.ofNullable(runs.get(runId));
    }

    @Override
    public synchronized List<ScenarioRun> all() {
        return Collections.unmodifiableList(new ArrayList<>(runs.values()));
    }

    @Override
    public synchronized Optional<ScenarioRun> activeRun() {
        return runs.values().stream()
                .filter(r -> r.status() == RunStatus.RUNNING || r.status() == RunStatus.PAUSED)
                .findFirst();
    }
}
