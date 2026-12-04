package com.ecotwins.demo.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Signed Signal Command view. Never exposes signature/nonce/ciphertext.
 *
 * @param commandId             nonblank command id
 * @param signalId              nonblank signal id
 * @param commandType           command type
 * @param authorizingDecisionId authorizing admin decision id (nullable)
 * @param timestamp             non-null real timestamp
 * @param verificationStatus    verification outcome label
 * @param applicationStatus     application outcome label
 * @param rejectionReason       rejection reason (nullable; sanitized)
 */
public record SignalCommandView(
        String commandId,
        String signalId,
        String commandType,
        String authorizingDecisionId,
        Instant timestamp,
        String verificationStatus,
        String applicationStatus,
        String rejectionReason) {

    public SignalCommandView {
        SegmentTrafficView.requireNonBlank(commandId, "commandId");
        SegmentTrafficView.requireNonBlank(signalId, "signalId");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
    }
}
