package com.ecotwins.demo.model;

import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Security verification event view. Never carries secret/payload/signature/ciphertext.
 *
 * @param eventId             nonblank event id
 * @param type                security event type
 * @param realTime            non-null real time
 * @param simulatedTime       simulated time (nullable)
 * @param actorId             actor id (nullable; sanitized)
 * @param subjectId           subject id (nullable; sanitized)
 * @param outcome             verification outcome
 * @param reason              sanitized reason (nullable)
 * @param sensitiveDataRedacted whether sensitive data was removed
 */
public record SecurityEventView(
        String eventId,
        SecurityEventType type,
        Instant realTime,
        LocalDateTime simulatedTime,
        String actorId,
        String subjectId,
        VerificationOutcome outcome,
        String reason,
        boolean sensitiveDataRedacted) {

    public SecurityEventView {
        SegmentTrafficView.requireNonBlank(eventId, "eventId");
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(realTime, "realTime must not be null");
        Objects.requireNonNull(outcome, "outcome must not be null");
    }
}
