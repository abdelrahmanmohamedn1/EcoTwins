package com.ecotwins.demo.audit;

import com.ecotwins.demo.error.DemoException;
import com.ecotwins.demo.security.SensitiveFieldGuard;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Centralizes audit event creation, redaction, causation ids and append-only recording.
 * Never records secrets/payloads/signatures/ciphertext/sensitive descriptions.
 */
public final class IntegrationAuditService {

    private final IntegrationAuditPort port;
    private final ConcurrentMap<String, AuditIdGenerator> generators = new ConcurrentHashMap<>();

    public IntegrationAuditService(IntegrationAuditPort port) {
        this.port = Objects.requireNonNull(port, "port must not be null");
    }

    public IntegrationAuditEvent record(String runId, AuditCategory category, LocalDateTime simulatedTime,
                                        Instant realTime, String actor, String action, String subjectId,
                                        String outcome, String reasonDetail, String causationId) {
        AuditIdGenerator gen = generators.computeIfAbsent(runId, AuditIdGenerator::new);
        String eventId = gen.next();
        IntegrationAuditEvent event = new IntegrationAuditEvent(
                eventId,
                runId,
                category,
                simulatedTime,
                realTime,
                clean(actor),
                clean(action),
                clean(subjectId),
                clean(outcome),
                clean(reasonDetail),
                clean(causationId));
        // defensive: never emit forbidden content
        requireNoSensitive(event);
        port.record(event);
        return event;
    }

    public java.util.List<IntegrationAuditEvent> readAll() {
        return port.readAll();
    }

    private static String clean(String s) {
        if (s == null) {
            return null;
        }
        String sanitized = SensitiveFieldGuard.sanitize(s);
        return sanitized.isBlank() ? null : sanitized;
    }

    private static void requireNoSensitive(IntegrationAuditEvent e) {
        check(e.actor());
        check(e.action());
        check(e.subjectId());
        check(e.outcome());
        check(e.reasonDetail());
        check(e.causationId());
        check(e.runId());
    }

    private static void check(String s) {
        if (s != null && SensitiveFieldGuard.isSensitiveKey(s)) {
            throw new DemoException("refusing to record sensitive audit content");
        }
    }
}
