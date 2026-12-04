package com.ecotwins.demo.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Emergency report view. NEVER exposes plaintext incident description, protected
 * payload, keys, signature, ciphertext, wrapped key or IV. Authenticity (sender
 * verification) is separate from incident confirmation.
 *
 * @param reportId             nonblank report id
 * @param senderId             sender id
 * @param sourceType           source type (e.g. institutional/driver)
 * @param segmentId            affected segment (nullable)
 * @param severity             severity label
 * @param state                report state
 * @param receivedSimulatedAt  non-null simulated receipt time
 * @param decisionId           admin decision id (nullable)
 * @param activeEmergencyId    active emergency id if accepted (nullable)
 */
public record ReportView(
        String reportId,
        String senderId,
        String sourceType,
        String segmentId,
        String severity,
        String state,
        LocalDateTime receivedSimulatedAt,
        String decisionId,
        String activeEmergencyId) {

    public ReportView {
        SegmentTrafficView.requireNonBlank(reportId, "reportId");
        Objects.requireNonNull(receivedSimulatedAt, "receivedSimulatedAt must not be null");
    }
}
