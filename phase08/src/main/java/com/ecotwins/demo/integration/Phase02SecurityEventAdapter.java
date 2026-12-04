package com.ecotwins.demo.integration;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.security.SecurityEventSanitizer;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;
import com.ecotwins.security.domain.AuditRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adapts Phase 02 {@link AuditRecord} values to {@link SecurityEventView}.
 * Applies {@link com.ecotwins.demo.security.SensitiveFieldGuard} to every
 * reason/detail; never exposes secrets; pass/reject outcomes preserved; sender
 * authenticity is NOT incident confirmation.
 */
public final class Phase02SecurityEventAdapter {

    private final SecurityEventSanitizer sanitizer = new SecurityEventSanitizer();

    public SecurityEventView map(AuditRecord record) {
        if (record == null) {
            return null;
        }
        SecurityEventType type = mapType(record.eventType());
        VerificationOutcome outcome = mapOutcome(record.outcome());
        // sanitized reason from details 'reason' only; never dump details map
        String rawReason = record.details() == null ? null : record.details().get("reason");
        String reason = sanitizer.sanitizeReason(rawReason);
        boolean redacted = rawReason != null && reason == null;
        // scan details keys for sensitive content; don't surface them
        if (record.details() != null) {
            for (java.util.Map.Entry<String, String> e : record.details().entrySet()) {
                if (com.ecotwins.demo.security.SensitiveFieldGuard.isSensitiveKey(e.getKey())) {
                    redacted = true;
                }
            }
        }
        return new SecurityEventView(
                safeEventId(record),
                type,
                record.occurredAt(),
                null,
                sanitizer.sanitizeId(record.actorId()),
                sanitizer.sanitizeId(record.subjectId()),
                outcome,
                reason,
                redacted);
    }

    public List<SecurityEventView> mapAll(List<AuditRecord> records) {
        List<SecurityEventView> out = new ArrayList<>();
        if (records == null) {
            return out;
        }
        for (AuditRecord r : records) {
            SecurityEventView v = map(r);
            if (v != null) {
                out.add(v);
            }
        }
        return out;
    }

    private String safeEventId(AuditRecord record) {
        String id = record.eventId();
        if (id == null || id.isBlank()) {
            return "phase02-event";
        }
        if (com.ecotwins.demo.security.SensitiveFieldGuard.isSensitiveKey(id)) {
            return com.ecotwins.demo.security.SensitiveFieldGuard.REDACTED;
        }
        return id;
    }

    private SecurityEventType mapType(String eventType) {
        if (eventType == null) {
            return SecurityEventType.SENDER_AUTHENTICATION;
        }
        String t = eventType.toUpperCase(Locale.ROOT);
        return switch (t) {
            case "INTEGRITY_REJECTED", "INTEGRITY_CHECK" -> SecurityEventType.INTEGRITY_CHECK;
            case "REPLAY_REJECTED", "STALE_REJECTED", "REPLAY_CHECK" -> SecurityEventType.REPLAY_CHECK;
            case "DECISION_ACCEPTED", "DECISION_REJECTED" -> SecurityEventType.ADMIN_DECISION_VERIFICATION;
            case "SIGNAL_COMMAND_ACCEPTED", "SIGNAL_COMMAND_REJECTED" -> SecurityEventType.SIGNAL_COMMAND_VERIFICATION;
            case "SIGNAL_COMMAND_APPLIED", "SIGNAL_COMMAND_APPLICATION" -> SecurityEventType.SIGNAL_COMMAND_APPLICATION;
            default -> SecurityEventType.SENDER_AUTHENTICATION; // MESSAGE_ACCEPTED/REJECTED, etc.
        };
    }

    private VerificationOutcome mapOutcome(String outcome) {
        if (outcome == null) {
            return VerificationOutcome.NOT_APPLICABLE;
        }
        String o = outcome.toUpperCase(Locale.ROOT);
        if (o.contains("REJECT") || o.contains("FAIL") || o.equals("REJECTED")) {
            return VerificationOutcome.REJECTED;
        }
        if (o.equals("ACCEPTED") || o.equals("OK") || o.contains("PASS")) {
            return VerificationOutcome.PASSED;
        }
        return VerificationOutcome.NOT_APPLICABLE;
    }
}
