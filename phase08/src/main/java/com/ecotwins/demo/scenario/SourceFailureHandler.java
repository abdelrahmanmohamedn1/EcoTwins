package com.ecotwins.demo.scenario;

import com.ecotwins.demo.audit.AuditCategory;
import com.ecotwins.demo.audit.IntegrationAuditService;
import com.ecotwins.demo.model.ViewAvailability;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Converts source exceptions into {@link ViewAvailability#failed} and records the
 * source failure; never replaces failure with stale data shown as current.
 */
public final class SourceFailureHandler {

    private final IntegrationAuditService audit;

    public SourceFailureHandler(IntegrationAuditService audit) {
        this.audit = audit;
    }

    public SourceFailureHandler() {
        this(null);
    }

    public <T> ViewAvailability<T> failed(String source, Throwable error, LocalDateTime simulatedAt) {
        String reason = source + " failed: " + safeMessage(error);
        return ViewAvailability.failed(reason, simulatedAt);
    }

    public <T> ViewAvailability<T> failed(String source, Throwable error, LocalDateTime simulatedAt,
                                          String runId, Instant realNow) {
        String reason = source + " failed: " + safeMessage(error);
        if (audit != null && runId != null) {
            audit.record(runId, AuditCategory.SOURCE, simulatedAt, realNow, source,
                    "SOURCE_FAILURE", source, "FAILED", safeMessage(error), null);
        }
        return ViewAvailability.failed(reason, simulatedAt);
    }

    public static String safeMessage(Throwable error) {
        if (error == null || error.getMessage() == null || error.getMessage().isBlank()) {
            return error == null ? "unknown error" : error.getClass().getSimpleName();
        }
        String m = error.getMessage();
        return m.length() > 200 ? m.substring(0, 200) : m;
    }
}
