package com.ecotwins.demo.audit;

import java.time.Instant;
import java.time.LocalDateTime;

/** Maps evaluation lifecycle to audit events. */
public final class EvaluationAuditMapper {

    private final IntegrationAuditService audit;

    public EvaluationAuditMapper(IntegrationAuditService audit) {
        this.audit = audit;
    }

    public void evaluationRequested(String runId, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.EVALUATION, simulated, real, "evaluation", "EVALUATION_REQUESTED", runId, "OK", null, null);
    }

    public void reportGenerated(String runId, String reportId, LocalDateTime simulated, Instant real, String causationId) {
        audit.record(runId, AuditCategory.EVALUATION, simulated, real, "evaluation", "REPORT_GENERATED", reportId, "OK", null, causationId);
    }

    public void unavailableMetric(String runId, String metricKey, String reason, LocalDateTime simulated, Instant real, String causationId) {
        audit.record(runId, AuditCategory.EVALUATION, simulated, real, "evaluation", "METRIC_UNAVAILABLE", metricKey, "UNAVAILABLE", reason, causationId);
    }

    public void evaluationUnavailable(String runId, String reason, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.EVALUATION, simulated, real, "evaluation", "EVALUATION_UNAVAILABLE", runId, "UNAVAILABLE", reason, null);
    }

    public void failed(String runId, String reason, LocalDateTime simulated, Instant real) {
        audit.record(runId, AuditCategory.FAILURE, simulated, real, "evaluation", "EVALUATION_FAILURE", runId, "FAILED", reason, null);
    }
}
