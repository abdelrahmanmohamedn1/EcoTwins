package com.ecotwins.demo.scenario;

import com.ecotwins.demo.model.IntegratedView;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.snapshot.IntegrationViewService;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Public scenario + view facade. */
public final class ScenarioFacade {

    private final ScenarioRunService runService;
    private final ScenarioCatalog catalog;
    private final EndToEndScenarioService endToEnd;
    private final ScenarioActionPort port;
    private final IntegrationViewService viewService;

    public ScenarioFacade(ScenarioRunService runService, ScenarioCatalog catalog, EndToEndScenarioService endToEnd,
                          ScenarioActionPort port, IntegrationViewService viewService) {
        this.runService = Objects.requireNonNull(runService, "runService must not be null");
        this.catalog = Objects.requireNonNull(catalog, "catalog must not be null");
        this.endToEnd = Objects.requireNonNull(endToEnd, "endToEnd must not be null");
        this.port = Objects.requireNonNull(port, "port must not be null");
        this.viewService = Objects.requireNonNull(viewService, "viewService must not be null");
    }

    public List<ScenarioDefinition> scenarios() {
        return catalog.all();
    }

    public ScenarioRun start(String scenarioId, LocalDateTime simulatedNow, Instant realNow) {
        return runService.start(scenarioId, simulatedNow, realNow);
    }

    public ScenarioRun step(String runId, LocalDateTime simulatedNow, Instant realNow) {
        return runService.step(runId, port, simulatedNow, realNow);
    }

    public ScenarioRun runToCompletion(String scenarioId, LocalDateTime startSimulated, Instant startReal) {
        return endToEnd.runToCompletion(scenarioId, startSimulated, startReal);
    }

    public ScenarioRun pause(String runId, LocalDateTime simulatedNow, Instant realNow) {
        return runService.pause(runId, simulatedNow, realNow);
    }

    public ScenarioRun resume(String runId, LocalDateTime simulatedNow, Instant realNow) {
        return runService.resume(runId, simulatedNow, realNow);
    }

    public ScenarioRun abort(String runId, String reason, LocalDateTime simulatedNow, Instant realNow) {
        return runService.abort(runId, reason, simulatedNow, realNow);
    }

    public ScenarioRun reset(String runId, LocalDateTime simulatedNow, Instant realNow) {
        return runService.reset(runId, simulatedNow, realNow);
    }

    public Optional<ScenarioRun> run(String runId) {
        return runService.find(runId);
    }

    /** Shared audit service; every transition is audited exactly once. */
    public com.ecotwins.demo.audit.IntegrationAuditService auditService() {
        return runService.auditService();
    }

    public IntegratedView view(String runId, LocalDateTime simulatedNow) {
        ScenarioRun run = runService.find(runId)
                .orElseThrow(() -> new com.ecotwins.demo.error.ScenarioException("unknown run: " + runId));
        return viewService.snapshot(run, simulatedNow);
    }
}
