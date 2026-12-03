package com.ecotwins.security.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * A party authorized to send messages in EcoTwins (FR-001).
 *
 * @param senderId        non-blank unique identity
 * @param category        role (FR-002); never null
 * @param status          lifecycle status; never null
 * @param registeredAt    registration time (UTC); never null
 * @param suspendedAt     when suspended, if currently/previously suspended; nullable
 * @param revokedAt       when revoked; nullable (terminal when set)
 * @param signingKeyId    id of the ACTIVE signing credential key; non-blank
 * @param encryptionKeyId id of the ACTIVE encryption credential key; non-blank
 */
public record RegisteredSender(
        String senderId,
        SenderCategory category,
        SenderStatus status,
        Instant registeredAt,
        Instant suspendedAt,
        Instant revokedAt,
        String signingKeyId,
        String encryptionKeyId) {

    public RegisteredSender {
        if (senderId == null || senderId.isBlank()) {
            throw new IllegalArgumentException("senderId must be non-blank");
        }
        Objects.requireNonNull(category, "category must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(registeredAt, "registeredAt must not be null");
        if (signingKeyId == null || signingKeyId.isBlank()) {
            throw new IllegalArgumentException("signingKeyId must be non-blank");
        }
        if (encryptionKeyId == null || encryptionKeyId.isBlank()) {
            throw new IllegalArgumentException("encryptionKeyId must be non-blank");
        }
    }

    public RegisteredSender withStatus(SenderStatus newStatus, Instant suspendedAt, Instant revokedAt) {
        return new RegisteredSender(senderId, category, newStatus, registeredAt, suspendedAt, revokedAt,
                signingKeyId, encryptionKeyId);
    }

    public RegisteredSender withSigningKeyId(String newSigningKeyId) {
        return new RegisteredSender(senderId, category, status, registeredAt, suspendedAt, revokedAt,
                newSigningKeyId, encryptionKeyId);
    }

    public RegisteredSender withEncryptionKeyId(String newEncryptionKeyId) {
        return new RegisteredSender(senderId, category, status, registeredAt, suspendedAt, revokedAt,
                signingKeyId, newEncryptionKeyId);
    }
}
