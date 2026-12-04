package com.ecotwins.demo.model;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable snapshot of a scenario run.
 *
 * @param runId            nonblank run id ({@code RUN-<scenarioId>-<UUID>})
 * @param scenarioId       nonblank scenario id
 * @param startedSimulatedAt simulated start; never null
 * @param startedRealAt    real start; never null
 * @param lastSimulatedAt  last simulated update; never null
 * @param lastRealAt       last real update; never null
 * @param status           run status
 * @param nextEventIndex   next event index (>= 0)
 * @param completedStages  immutable set of completed stages
 * @param failureReasons   immutable list of recorded failure reasons
 * @param configuration    immutable configuration copied from the scenario
 * @param warnings         immutable list of warnings
 */
public record ScenarioRun(
        String runId,
        String scenarioId,
        LocalDateTime startedSimulatedAt,
        Instant startedRealAt,
        LocalDateTime lastSimulatedAt,
        Instant lastRealAt,
        RunStatus status,
        int nextEventIndex,
        Set<ScenarioStage> completedStages,
        List<String> failureReasons,
        Map<String, String> configuration,
        List<String> warnings) {

    public ScenarioRun {
        Objects.requireNonNull(runId, "runId must not be null");
        if (runId.isBlank()) {
            throw new IllegalArgumentException("runId must be nonblank");
        }
        Objects.requireNonNull(scenarioId, "scenarioId must not be null");
        if (scenarioId.isBlank()) {
            throw new IllegalArgumentException("scenarioId must be nonblank");
        }
        Objects.requireNonNull(startedSimulatedAt, "startedSimulatedAt must not be null");
        Objects.requireNonNull(startedRealAt, "startedRealAt must not be null");
        Objects.requireNonNull(lastSimulatedAt, "lastSimulatedAt must not be null");
        Objects.requireNonNull(lastRealAt, "lastRealAt must not be null");
        Objects.requireNonNull(status, "status must not be null");
        if (nextEventIndex < 0) {
            throw new IllegalArgumentException("nextEventIndex must be >= 0");
        }

        Set<ScenarioStage> stageCopy = EnumSet.noneOf(ScenarioStage.class);
        if (completedStages != null) {
            stageCopy.addAll(completedStages);
        }
        completedStages = Collections.unmodifiableSet(stageCopy);

        failureReasons = copyList(failureReasons);
        warnings = copyList(warnings);

        Map<String, String> configCopy = new LinkedHashMap<>();
        if (configuration != null) {
            configCopy.putAll(configuration);
        }
        configuration = Collections.unmodifiableMap(configCopy);
    }

    private static List<String> copyList(List<String> in) {
        List<String> copy = new ArrayList<>();
        if (in != null) {
            copy.addAll(in);
        }
        return Collections.unmodifiableList(copy);
    }

    public ScenarioRun withAdvanced(int nextEventIndex, LocalDateTime simulatedAt, Instant realAt) {
        return new ScenarioRun(runId, scenarioId, startedSimulatedAt, startedRealAt,
                simulatedAt, realAt, status, nextEventIndex, completedStages, failureReasons,
                configuration, warnings);
    }

    public ScenarioRun withStatus(RunStatus status, LocalDateTime simulatedAt, Instant realAt) {
        return new ScenarioRun(runId, scenarioId, startedSimulatedAt, startedRealAt,
                simulatedAt, realAt, status, nextEventIndex, completedStages, failureReasons,
                configuration, warnings);
    }

    public ScenarioRun withCompletedStage(ScenarioStage stage) {
        Set<ScenarioStage> copy = EnumSet.noneOf(ScenarioStage.class);
        copy.addAll(completedStages);
        copy.add(Objects.requireNonNull(stage, "stage must not be null"));
        return new ScenarioRun(runId, scenarioId, startedSimulatedAt, startedRealAt,
                lastSimulatedAt, lastRealAt, status, nextEventIndex, copy, failureReasons,
                configuration, warnings);
    }

    public ScenarioRun withFailure(String reason, LocalDateTime simulatedAt, Instant realAt) {
        List<String> copy = new ArrayList<>(failureReasons);
        copy.add(Objects.requireNonNull(reason, "reason must not be null"));
        return new ScenarioRun(runId, scenarioId, startedSimulatedAt, startedRealAt,
                simulatedAt, realAt, status, nextEventIndex, completedStages, copy,
                configuration, warnings);
    }

    public ScenarioRun withWarning(String warning) {
        List<String> copy = new ArrayList<>(warnings);
        copy.add(Objects.requireNonNull(warning, "warning must not be null"));
        return new ScenarioRun(runId, scenarioId, startedSimulatedAt, startedRealAt,
                lastSimulatedAt, lastRealAt, status, nextEventIndex, completedStages, failureReasons,
                configuration, copy);
    }

    /** Terminal when COMPLETED, INCOMPLETE or ABORTED. */
    public boolean isTerminal() {
        return status == RunStatus.COMPLETED || status == RunStatus.INCOMPLETE || status == RunStatus.ABORTED;
    }

    /** True only when status is COMPLETED. */
    public boolean isComplete() {
        return status == RunStatus.COMPLETED;
    }
}
