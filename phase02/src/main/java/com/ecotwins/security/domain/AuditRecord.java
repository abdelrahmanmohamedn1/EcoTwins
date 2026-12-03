package com.ecotwins.security.domain;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Security audit event (FR-030). {@code details} must never contain plaintext
 * sensitive payloads, private key material, or passwords. The map is copied and
 * made unmodifiable; redaction is applied again at output time by the logger.
 */
public record AuditRecord(
        String eventId,
        Instant occurredAt,
        String eventType,
        String actorId,
        String subjectId,
        String outcome,
        Map<String, String> details) {

    public AuditRecord {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("eventId must be non-blank");
        }
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType must be non-blank");
        }
        Objects.requireNonNull(outcome, "outcome must not be null");
        Map<String, String> copy = new TreeMap<>();
        if (details != null) {
            for (Map.Entry<String, String> e : details.entrySet()) {
                String k = e.getKey() == null ? "" : e.getKey();
                copy.put(k, e.getValue());
            }
        }
        details = java.util.Collections.unmodifiableMap(copy);
    }

    public AuditRecord(
            String eventId,
            Instant occurredAt,
            String eventType,
            String actorId,
            String subjectId,
            String outcome) {
        this(eventId, occurredAt, eventType, actorId, subjectId, outcome, Map.of());
    }
}
