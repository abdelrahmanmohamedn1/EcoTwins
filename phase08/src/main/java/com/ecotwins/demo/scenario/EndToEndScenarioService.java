package com.ecotwins.demo.scenario;

import com.ecotwins.demo.model.ScenarioRun;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Runs a scenario to completion by stepping every event in order.
 */
public final class EndToEndScenarioService {

    private final ScenarioRunService runService;
    private final ScenarioActionPort port;

    public EndToEndScenarioService(ScenarioRunService runService, ScenarioActionPort port) {
        this.runService = Objects.requireNonNull(runService, "runService must not be null");
        this.port = Objects.requireNonNull(port, "port must not be null");
    }

    public ScenarioRun runToCompletion(String scenarioId, LocalDateTime startSimulated, Instant startReal) {
        ScenarioRun run = runService.start(scenarioId, startSimulated, startReal);
        int guard = 0;
        int maxSteps = 10_000;
        while (!run.isTerminal() && guard++ < maxSteps) {
            // monotonic simulated time advance per step; callers' fixed clocks preserved
            run = runService.step(run.runId(), port,
                    run.lastSimulatedAt().plusMinutes(1), startReal.plusSeconds(guard), null);
        }
        return run;
    }

    public ScenarioActionPort port() {
        return port;
    }

    /** Shared audit service from the run service. */
    public com.ecotwins.demo.audit.IntegrationAuditService auditService() {
        return runService.auditService();
    }
}