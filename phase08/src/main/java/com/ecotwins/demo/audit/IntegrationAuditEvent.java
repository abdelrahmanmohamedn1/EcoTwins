package com.ecotwins.demo.audit;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Append-only integration audit event. Contains NO secrets, payloads, signatures,
 * ciphertext, wrapped keys, IVs or sensitive report descriptions.
 *
 * @param eventId       nonblank event id (AUD-<runId>-<six-digit-sequence>)
 * @param runId         run id
 * @param category      audit category
 * @param simulatedTime simulated time
 * @param realTime      real time
 * @param actor         actor
 * @param action        action
 * @param subjectId     subject id (nullable; sanitized)
 * @param outcome       outcome
 * @param reasonDetail  sanitized reason (nullable)
 * @param causationId   causation id for traceability (nullable)
 */
public record IntegrationAuditEvent(
        String eventId,
        String runId,
        AuditCategory category,
        LocalDateTime simulatedTime,
        Instant realTime,
        String actor,
        String action,
        String subjectId,
        String outcome,
        String reasonDetail,
        String causationId) {

    public IntegrationAuditEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        if (eventId.isBlank()) {
            throw new IllegalArgumentException("eventId must be nonblank");
        }
        Objects.requireNonNull(category, "category must not be null");
    }
}
