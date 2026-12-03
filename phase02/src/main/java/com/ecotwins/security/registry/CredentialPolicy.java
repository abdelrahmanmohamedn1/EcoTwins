package com.ecotwins.security.registry;

import com.ecotwins.security.domain.CredentialPurpose;
import com.ecotwins.security.domain.CredentialRecord;
import com.ecotwins.security.domain.CredentialStatus;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Shared, fail-closed authorization checks for senders + credentials (FR-005, FR-006, FR-011, T064).
 * Used consistently by authentication, message, decision, and signal verification.
 */
public final class CredentialPolicy {

    private CredentialPolicy() {
    }

    /** Result of a credential check. */
    public enum CredentialVerdict {
        OK_ACTIVE,
        OK_RETIRED,
        REJECT_SENDER_NOT_ACTIVE,
        REJECT_UNKNOWN_SENDER,
        REJECT_CREDENTIAL_MISSING,
        REJECT_CREDENTIAL_WRONG_PURPOSE,
        REJECT_CREDENTIAL_REVOKED,
        REJECT_CREDENTIAL_RETIRED_TOO_LATE,
        REJECT_STALE,
        REJECT_CREDENTIAL_RETIRED_STALE
    }

    /** Sender must exist and be ACTIVE. */
    public static CredentialVerdict checkSenderActive(Optional<RegisteredSender> sender) {
        if (sender.isEmpty()) {
            return CredentialVerdict.REJECT_UNKNOWN_SENDER;
        }
        if (sender.get().status() != SenderStatus.ACTIVE) {
            return CredentialVerdict.REJECT_SENDER_NOT_ACTIVE;
        }
        return CredentialVerdict.OK_ACTIVE;
    }

    /**
     * Check a credential for use at message {@code messageTimestamp} as of {@code now}.
     *
     * <ul>
     *   <li>{@code REVOKED} &rarr; reject;</li>
     *   <li>{@code RETIRED} &rarr; accept only when {@code messageTimestamp <= retiredAt}
     *       and the message is still within {@code freshnessWindow};</li>
     *   <li>{@code ACTIVE} &rarr; accept.</li>
     * </ul>
     */
    public static CredentialVerdict checkCredential(
            Optional<CredentialRecord> credential,
            CredentialPurpose requiredPurpose,
            Instant messageTimestamp,
            Instant now,
            Duration freshnessWindow) {

        if (credential.isEmpty()) {
            return CredentialVerdict.REJECT_CREDENTIAL_MISSING;
        }
        CredentialRecord c = credential.get();
        if (c.purpose() != requiredPurpose) {
            return CredentialVerdict.REJECT_CREDENTIAL_WRONG_PURPOSE;
        }
        // active keys still require a fresh, not-future-dated message
        if (c.status() == CredentialStatus.ACTIVE) {
            if (!isFresh(messageTimestamp, now, freshnessWindow)) {
                return CredentialVerdict.REJECT_STALE;
            }
            return CredentialVerdict.OK_ACTIVE;
        }
        return switch (c.status()) {
            case ACTIVE -> CredentialVerdict.OK_ACTIVE;
            case REVOKED -> CredentialVerdict.REJECT_CREDENTIAL_REVOKED;
            case RETIRED -> checkRetired(c, messageTimestamp, now, freshnessWindow);
        };
    }

    private static CredentialVerdict checkRetired(CredentialRecord c, Instant messageTimestamp, Instant now, Duration window) {
        Instant retiredAt = c.retiredAt();
        if (retiredAt == null) {
            return CredentialVerdict.REJECT_CREDENTIAL_REVOKED;
        }
        if (messageTimestamp != null && messageTimestamp.isAfter(retiredAt)) {
            // a message issued after retirement must use the new key
            return CredentialVerdict.REJECT_CREDENTIAL_RETIRED_TOO_LATE;
        }
        if (!isFresh(messageTimestamp, now, window)) {
            return CredentialVerdict.REJECT_CREDENTIAL_RETIRED_STALE;
        }
        return CredentialVerdict.OK_RETIRED;
    }

    /** Within-window and not future-dated. Boundary: timestamp == now - window is accepted; timestamp == now accepted. */
    public static boolean isFresh(Instant timestamp, Instant now, Duration window) {
        if (timestamp == null || now == null || window == null) {
            return false;
        }
        if (timestamp.isAfter(now)) {
            return false;
        }
        return !timestamp.isBefore(now.minus(window));
    }

    public static boolean isAccepted(CredentialVerdict verdict) {
        return verdict == CredentialVerdict.OK_ACTIVE || verdict == CredentialVerdict.OK_RETIRED;
    }
}
