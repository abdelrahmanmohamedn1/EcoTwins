package com.ecotwins.demo.security;

import com.ecotwins.demo.model.SecurityEventView;

/**
 * Normalizes reason text, removes forbidden values, guarantees no
 * signature/key/ciphertext bytes reach a view.
 */
public final class SecurityEventSanitizer {

    public String sanitizeReason(String reason) {
        if (reason == null) {
            return null;
        }
        String s = SensitiveFieldGuard.sanitize(reason.trim());
        SensitiveFieldGuard.requireRedacted(s);
        return s.isBlank() ? null : s;
    }

    public String sanitizeId(String id) {
        if (id == null) {
            return null;
        }
        if (SensitiveFieldGuard.isSensitiveKey(id)) {
            return SensitiveFieldGuard.REDACTED;
        }
        return id;
    }

    public SecurityEventView sanitize(SecurityEventView event) {
        if (event == null) {
            return null;
        }
        String reason = sanitizeReason(event.reason());
        boolean redacted = event.sensitiveDataRedacted() || reason == null && event.reason() != null;
        return new SecurityEventView(
                event.eventId(),
                event.type(),
                event.realTime(),
                event.simulatedTime(),
                sanitizeId(event.actorId()),
                sanitizeId(event.subjectId()),
                event.outcome(),
                reason,
                redacted);
    }

    public SecurityEventSanitizer() {
    }
}
