package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.AuditCategory;
import com.ecotwins.demo.audit.IntegrationAuditPort;
import com.ecotwins.demo.audit.IntegrationAuditService;
import com.ecotwins.demo.audit.ScenarioAuditMapper;
import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioEvent;
import com.ecotwins.demo.model.ScenarioEventType;
import com.ecotwins.demo.model.ScenarioStage;
import com.ecotwins.demo.model.ScenarioRun;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Deterministic scenario run control. No clock reads; callers pass simulated and
 * real time. Every transition is audited exactly once; no event executes while
 * paused; terminal states are protected; duplicate steps cannot double-execute.
 */
public final class ScenarioRunService {

    private final ScenarioRunStore store;
    private final ScenarioCatalog catalog;
    private final IntegrationAuditPort auditPort;
    private final IntegrationAuditService auditService;
    private final ScenarioAuditMapper audit;
    private final ScenarioDefinitionValidator validator = new ScenarioDefinitionValidator();

    public ScenarioRunService(ScenarioRunStore store, ScenarioCatalog catalog, IntegrationAuditPort auditPort) {
        this.store = Objects.requireNonNull(store, "store must not be null");
        this.catalog = Objects.requireNonNull(catalog, "catalog must not be null");
        this.auditPort = Objects.requireNonNull(auditPort, "auditPort must not be null");
        this.auditService = new IntegrationAuditService(auditPort);
        this.audit = new ScenarioAuditMapper(auditService);
    }

    public IntegrationAuditService auditService() {
        return auditService;
    }

    /** Start a run: RUNNING at index 0, SETUP marked, configuration copied, audited. */
    public synchronized ScenarioRun start(String scenarioId, LocalDateTime simulatedNow, Instant realNow) {
        ScenarioDefinition definition = catalog.require(scenarioId);
        validator.validate(definition);
        if (store.activeRun().isPresent()) {
            ScenarioRun active = store.activeRun().get();
            throw new ScenarioException("a run is already active: " + active.runId());
        }
        String runId = "RUN-" + scenarioId + "-" + UUID.randomUUID();
        ScenarioRun run = new ScenarioRun(
                runId, scenarioId, simulatedNow, realNow, simulatedNow, realNow,
                RunStatus.RUNNING, 0, Set.of(ScenarioStage.SETUP), List.of(),
                definition.configuration(), List.of());
        insertNew(store, run);
        audit.scenarioStarted(runId, scenarioId, simulatedNow, realNow);
        return run;
    }

    public synchronized ScenarioRun pause(String runId, LocalDateTime simulatedNow, Instant realNow) {
        ScenarioRun run = require(runId);
        if (run.isTerminal()) {
            throw new ScenarioException("cannot pause terminal run " + runId);
        }
        if (run.status() == RunStatus.PAUSED) {
            throw new ScenarioException("run already paused " + runId);
        }
        ScenarioRun updated = run.withStatus(RunStatus.PAUSED, simulatedNow, realNow);
        store.save(updated);
        audit.paused(runId, simulatedNow, realNow);
        return updated;
    }

    public synchronized ScenarioRun resume(String runId, LocalDateTime simulatedNow, Instant realNow) {
        ScenarioRun run = require(runId);
        if (run.isTerminal()) {
            throw new ScenarioException("cannot resume terminal run " + runId);
        }
        if (run.status() != RunStatus.PAUSED) {
            throw new ScenarioException("cannot resume run not paused " + runId);
        }
        ScenarioRun updated = run.withStatus(RunStatus.RUNNING, simulatedNow, realNow);
        store.save(updated);
        audit.resumed(runId, simulatedNow, realNow);
        return updated;
    }

    public synchronized ScenarioRun abort(String runId, String reason, LocalDateTime simulatedNow, Instant realNow) {
        ScenarioRun run = require(runId);
        if (run.isTerminal()) {
            throw new ScenarioException("cannot abort terminal run " + runId);
        }
        ScenarioRun updated = run.withStatus(RunStatus.ABORTED, simulatedNow, realNow);
        if (reason != null && !reason.isBlank()) {
            updated = updated.withFailure(reason, simulatedNow, realNow);
        }
        store.save(updated);
        audit.aborted(runId, reason, simulatedNow, realNow);
        return updated;
    }

    public Optional<ScenarioRun> find(String runId) {
        return store.find(runId);
    }

    public List<ScenarioRun> all() {
        return store.all();
    }

    /** Execute exactly one event. */
    public ScenarioRun step(String runId, ScenarioActionPort port, LocalDateTime simulatedNow, Instant realNow) {
        return step(runId, port, simulatedNow, realNow, null);
    }

    /** Execute exactly one event; EVALUATE may invoke a supplied evaluation callback. */
    public synchronized ScenarioRun step(String runId, ScenarioActionPort port, LocalDateTime simulatedNow,
                                         Instant realNow, EvaluationCallback evaluationCallback) {
        ScenarioRun run = require(runId);
        if (run.isTerminal()) {
            throw new ScenarioException("cannot step terminal run " + runId);
        }
        if (run.status() != RunStatus.RUNNING) {
            throw new ScenarioException("cannot step run that is not RUNNING " + runId);
        }
        ScenarioDefinition definition = catalog.require(run.scenarioId());
        int index = run.nextEventIndex();
        if (index >= definition.events().size()) {
            throw new ScenarioException("no event at index " + index + " for run " + runId);
        }
        ScenarioEvent event = definition.events().get(index);
        Objects.requireNonNull(port, "port must not be null");

        String causationId = null;
        try {
            port.handle(definition, event, simulatedNow, realNow);
            // EVALUATE event can invoke a supplied evaluation callback (T129)
            if (event.type() == ScenarioEventType.EVALUATE) {
                if (evaluationCallback != null) {
                    try {
                        evaluationCallback.evaluate(definition, event, run, simulatedNow, realNow);
                    } catch (RuntimeException evalError) {
                        // explicit unavailable result; never fabricate evaluation
                        String warn = "evaluation unavailable: " + SourceFailureHandler.safeMessage(evalError);
                        auditService.record(runId, AuditCategory.EVALUATION, simulatedNow, realNow,
                                "evaluation", "EVALUATION_UNAVAILABLE", event.eventId(), "UNAVAILABLE", warn, null);
                        // re-create run with warning appended; still proceed
                        ScenarioRun withWarn = run.withWarning(warn);
                        run = withWarn;
                    }
                }
            }
        } catch (RuntimeException e) {
            // failure: INCOMPLETE, record reason, preserve prior stages, no COMPLETED
            String reason = event.type().name() + " failed: " + SourceFailureHandler.safeMessage(e);
            ScenarioRun failed = run.withStatus(RunStatus.INCOMPLETE, simulatedNow, realNow)
                    .withFailure(reason, simulatedNow, realNow);
            store.save(failed);
            audit.failed(runId, reason, null, simulatedNow, realNow);
            return failed;
        }

        ScenarioRun advanced = run.withCompletedStage(event.stage())
                .withAdvanced(index + 1, simulatedNow, realNow);

        boolean lastEvent = (index + 1) >= definition.events().size();
        if (lastEvent) {
            // ensure all required stages complete; never invent success
            Set<ScenarioStage> required = validator.requiredStages(definition);
            if (advanced.completedStages().containsAll(required)) {
                advanced = advanced.withStatus(RunStatus.COMPLETED, simulatedNow, realNow);
                store.save(advanced);
                audit.stageCompleted(runId, event.stage(), causationId, simulatedNow, realNow);
                audit.completed(runId, simulatedNow, realNow);
                return advanced;
            } else {
                Set<ScenarioStage> completedSnapshot = advanced.completedStages();
                List<String> missing = required.stream()
                        .filter(s -> !completedSnapshot.contains(s))
                        .map(Enum::name).toList();
                String reason = "missing required stages at completion: " + missing;
                ScenarioRun incomplete = advanced.withStatus(RunStatus.INCOMPLETE, simulatedNow, realNow)
                        .withFailure(reason, simulatedNow, realNow);
                store.save(incomplete);
                audit.stageCompleted(runId, event.stage(), causationId, simulatedNow, realNow);
                audit.failed(runId, reason, null, simulatedNow, realNow);
                return incomplete;
            }
        }

        store.save(advanced);
        audit.stageCompleted(runId, event.stage(), causationId, simulatedNow, realNow);
        return advanced;
    }

    /** Reset: abort old run (reason RESET), create fresh run, preserve audit history. */
    public synchronized ScenarioRun reset(String runId, LocalDateTime simulatedNow, Instant realNow) {
        ScenarioRun old = require(runId);
        String scenarioId = old.scenarioId();
        // abort old if nonterminal
        if (!old.isTerminal()) {
            ScenarioRun aborted = old.withStatus(RunStatus.ABORTED, simulatedNow, realNow).withFailure("RESET", simulatedNow, realNow);
            store.save(aborted);
            audit.aborted(runId, "RESET", simulatedNow, realNow);
        }
        ScenarioDefinition definition = catalog.require(scenarioId);
        String newRunId = "RUN-" + scenarioId + "-" + UUID.randomUUID();
        ScenarioRun fresh = new ScenarioRun(
                newRunId, scenarioId, simulatedNow, realNow, simulatedNow, realNow,
                RunStatus.RUNNING, 0, Set.of(ScenarioStage.SETUP), List.of(),
                definition.configuration(), List.of());
        insertNew(store, fresh);
        audit.reset(runId, newRunId, simulatedNow, realNow);
        audit.scenarioStarted(newRunId, scenarioId, simulatedNow, realNow);
        return fresh;
    }

    private ScenarioRun require(String runId) {
        return store.find(runId).orElseThrow(() -> new ScenarioException("unknown run: " + runId));
    }

    public IntegrationAuditPort auditPort() {
        return auditPort;
    }

    private static void insertNew(ScenarioRunStore store, ScenarioRun run) {
        if (store instanceof InMemoryScenarioRunStore mem) {
            mem.insertNew(run);
        } else {
            store.save(run);
        }
    }
}

