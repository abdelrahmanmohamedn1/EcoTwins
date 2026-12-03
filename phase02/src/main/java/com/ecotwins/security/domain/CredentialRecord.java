package com.ecotwins.security.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Lifecycle record for a single credential key (FR-010).
 *
 * @param keyId        non-blank id of the key material in the {@code KeyManager}
 * @param ownerSenderId non-blank id of the owning sender
 * @param purpose      SIGNING or ENCRYPTION
 * @param status       ACTIVE / RETIRED / REVOKED (REVOKED terminal)
 * @param createdAt    creation time; never null
 * @param retiredAt    when retired; nullable
 * @param revokedAt    when revoked; nullable
 */
public record CredentialRecord(
        String keyId,
        String ownerSenderId,
        CredentialPurpose purpose,
        CredentialStatus status,
        Instant createdAt,
        Instant retiredAt,
        Instant revokedAt) {

    public CredentialRecord {
        if (keyId == null || keyId.isBlank()) {
            throw new IllegalArgumentException("keyId must be non-blank");
        }
        if (ownerSenderId == null || ownerSenderId.isBlank()) {
            throw new IllegalArgumentException("ownerSenderId must be non-blank");
        }
        Objects.requireNonNull(purpose, "purpose must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public CredentialRecord withStatus(CredentialStatus newStatus, Instant retiredAt, Instant revokedAt) {
        return new CredentialRecord(keyId, ownerSenderId, purpose, newStatus, createdAt, retiredAt, revokedAt);
    }
}
