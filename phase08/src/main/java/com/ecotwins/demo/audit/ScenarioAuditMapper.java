package com.ecotwins.demo.audit;

import com.ecotwins.demo.model.ScenarioStage;

import java.time.Instant;
import java.time.LocalDateTime;

/** Maps scenario lifecycle to audit events. */
public final class ScenarioAuditMapper {

    private final IntegrationAuditService audit;

    public ScenarioAuditMapper(IntegrationAuditService audit) {
        this.audit = audit;
    }

    public void scenarioStarted(String runId, String scenarioId, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.SCENARIO, simulated, real, "scenario", "START", scenarioId, "OK", null, null);
    }

    public void stageCompleted(String runId, ScenarioStage stage, String causationId, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.STAGE, simulated, real, "scenario", "STAGE_COMPLETED", stage.name(), "OK", null, causationId);
    }

    public void stageAction(String runId, ScenarioStage stage, String action, String causationId, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.STAGE, simulated, real, "scenario", action, stage.name(), "OK", null, causationId);
    }

    public void paused(String runId, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.SCENARIO, simulated, real, "scenario", "PAUSE", runId, "OK", null, null);
    }

    public void resumed(String runId, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.SCENARIO, simulated, real, "scenario", "RESUME", runId, "OK", null, null);
    }

    public void reset(String runId, String newRunId, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.SCENARIO, simulated, real, "scenario", "RESET", newRunId, "OK", null, null);
    }

    public void aborted(String runId, String reason, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.SCENARIO, simulated, real, "scenario", "ABORT", runId, "OK", reason, null);
    }

    public void completed(String runId, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.SCENARIO, simulated, real, "scenario", "COMPLETED", runId, "OK", null, null);
    }

    public void failed(String runId, String reason, String causationId, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.FAILURE, simulated, real, "scenario", "FAILURE", runId, "FAILED", reason, causationId);
    }
}
