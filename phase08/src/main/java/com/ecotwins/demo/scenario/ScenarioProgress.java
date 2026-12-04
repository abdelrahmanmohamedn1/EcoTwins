package com.ecotwins.demo.scenario;

import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.model.ScenarioStage;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Computes progress from a run + definition. */
public final class ScenarioProgress {

    public Set<ScenarioStage> completedStages(ScenarioRun run) {
        return Set.copyOf(run.completedStages());
    }

    /** Required stages not yet completed. */
    public List<ScenarioStage> remainingStages(ScenarioRun run, ScenarioDefinition definition) {
        Objects.requireNonNull(run, "run must not be null");
        Objects.requireNonNull(definition, "definition must not be null");
        Set<ScenarioStage> required = new ScenarioDefinitionValidator().requiredStages(definition);
        Set<ScenarioStage> remaining = EnumSet.noneOf(ScenarioStage.class);
        remaining.addAll(required);
        remaining.removeAll(run.completedStages());
        List<ScenarioStage> out = new ArrayList<>(remaining);
        out.sort(java.util.Comparator.naturalOrder());
        return out;
    }

    /** Next stage to execute, or null when terminal/done. */
    public ScenarioStage nextStage(ScenarioRun run, ScenarioDefinition definition) {
        if (run.isTerminal()) {
            return null;
        }
        int index = run.nextEventIndex();
        if (index >= definition.events().size()) {
            return null;
        }
        return definition.events().get(index).stage();
    }

    /** Completion percentage 0..100. */
    public double completionPercentage(ScenarioRun run, ScenarioDefinition definition) {
        Set<ScenarioStage> required = new ScenarioDefinitionValidator().requiredStages(definition);
        if (required.isEmpty()) {
            return run.isTerminal() ? 100.0 : 0.0;
        }
        if (run.isComplete()) {
            return 100.0;
        }
        long done = required.stream().filter(run.completedStages()::contains).count();
        return Math.round(100.0 * done / required.size() * 100.0) / 100.0;
    }
}
