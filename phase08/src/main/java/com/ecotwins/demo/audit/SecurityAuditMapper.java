package com.ecotwins.demo.audit;

import com.ecotwins.demo.model.SecurityEventView;

import java.time.Instant;
import java.time.LocalDateTime;

/** Maps visible security pass/reject events to audit records without source-sensitive details. */
public final class SecurityAuditMapper {

    private final IntegrationAuditService audit;

    public SecurityAuditMapper(IntegrationAuditService audit) {
        this.audit = audit;
    }

    public void map(String runId, SecurityEventView event, LocalDateTime simulatedNow) {
        if (event == null) {
            return;
        }
        Instant real = event.realTime();
        LocalDateTime simulated = event.simulatedTime() != null ? event.simulatedTime() : simulatedNow;
        String outcome = switch (event.outcome()) {
            case PASSED -> "PASSED";
            case REJECTED -> "REJECTED";
            case NOT_APPLICABLE -> "NOT_APPLICABLE";
        };
        audit.record(runId, com.ecotwins.demo.audit.AuditCategory.SECURITY, simulated, real,
                event.actorId(), event.type().name(), event.subjectId(), outcome, event.reason(), event.eventId());
    }
}
