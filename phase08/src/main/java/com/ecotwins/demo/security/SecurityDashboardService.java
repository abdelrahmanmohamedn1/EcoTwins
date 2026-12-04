package com.ecotwins.demo.security;

import com.ecotwins.demo.audit.IntegrationAuditService;
import com.ecotwins.demo.audit.SecurityAuditMapper;
import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.model.SecurityStatusView;
import com.ecotwins.demo.scenario.SourceFailureHandler;
import com.ecotwins.demo.source.SecurityViewSource;
import com.ecotwins.demo.view.SecurityViewBuilder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Assembles security events, applies redaction, returns {@link SecurityStatusView}
 * with source-failure handling. Sender authenticity is separate from incident
 * confirmation.
 */
public final class SecurityDashboardService {

    private final SecurityViewSource source;
    private final SecurityViewBuilder builder = new SecurityViewBuilder();
    private final SecurityEventSanitizer sanitizer = new SecurityEventSanitizer();
    private final SourceFailureHandler sourceFailureHandler;
    private final SecurityAuditMapper auditMapper;

    public SecurityDashboardService(SecurityViewSource source) {
        this(source, null, null);
    }

    public SecurityDashboardService(SecurityViewSource source, IntegrationAuditService auditService,
                                    SourceFailureHandler sourceFailureHandler) {
        this.source = Objects.requireNonNull(source, "source must not be null");
        this.auditMapper = auditService == null ? null : new SecurityAuditMapper(auditService);
        this.sourceFailureHandler = sourceFailureHandler == null ? new SourceFailureHandler() : sourceFailureHandler;
    }

    public SecurityStatusView snapshot(LocalDateTime simulatedNow) {
        List<SecurityEventView> raw;
        try {
            raw = source.events();
        } catch (RuntimeException e) {
            return builder.unavailable(simulatedNow, "security source failed: " + SourceFailureHandler.safeMessage(e));
        }
        List<SecurityEventView> sanitized = new ArrayList<>();
        for (SecurityEventView e : raw) {
            try {
                SecurityEventView clean = sanitizer.sanitize(e);
                sanitized.add(clean);
            } catch (RuntimeException ignored) {
                // drop unsafe event but don't hide others
            }
        }
        SecurityStatusView view = builder.build(simulatedNow, sanitized);
        // honest status: empty source -> available but empty
        return view;
    }

    /** Failed-source variant returning UNAVAILABLE. */
    public SecurityStatusView snapshotOrUnavailable(LocalDateTime simulatedNow) {
        try {
            return snapshot(simulatedNow);
        } catch (RuntimeException e) {
            return builder.unavailable(simulatedNow, SourceFailureHandler.safeMessage(e));
        }
    }

    public DataAvailability availability() {
        return DataAvailability.AVAILABLE;
    }
}
