package com.ecotwins.security.registry;

import com.ecotwins.security.audit.AuditEvents;
import com.ecotwins.security.audit.AuditLogger;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.domain.AuditRecord;
import com.ecotwins.security.domain.CredentialPurpose;
import com.ecotwins.security.domain.CredentialRecord;
import com.ecotwins.security.domain.CredentialStatus;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.error.RegistrationException;
import com.ecotwins.security.keys.KeyManager;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Enrolls senders, generates their keys, and manages key lifecycle (FR-003, FR-006, FR-010, FR-011).
 *
 * <ul>
 *   <li>{@link #register} creates a signing + encryption key pair, records two ACTIVE credentials,
 *       rejects duplicate ids/category problems, writes an audit event;</li>
 *   <li>{@link #rotateKeys} creates new keys, marks old ones RETIRED (never revives REVOKED);</li>
 *   <li>{@link #suspendSender}/{@link #reactivateSender}/{@link #revokeSender} manage sender status;
 *       REVOKED is terminal; reactivation never revives REVOKED credentials;</li>
 *   <li>{@link #revokeCredential} revokes a single key immediately.</li>
 * </ul>
 */
public final class RegistrationAuthority {

    private final SenderRegistry registry;
    private final KeyManager keyManager;
    private final AuditLogger auditLogger;
    private final SecureRandomProvider random;
    private final Clock clock;

    public RegistrationAuthority(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger) {
        this(registry, keyManager, auditLogger, new SecureRandomProvider(), Clock.systemUTC());
    }

    public RegistrationAuthority(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger,
                                 SecureRandomProvider random, Clock clock) {
        this.registry = registry;
        this.keyManager = keyManager;
        this.auditLogger = auditLogger;
        this.random = random;
        this.clock = clock;
    }

    /** Register a sender; generates fresh signing + encryption keys; audits. */
    public RegisteredSender register(String senderId, SenderCategory category) {
        if (senderId == null || senderId.isBlank()) {
            throw new RegistrationException("senderId must be non-blank");
        }
        if (category == null) {
            throw new RegistrationException("unsupported sender category");
        }
        if (registry.exists(senderId)) {
            throw new RegistrationException("duplicate senderId");
        }
        Instant now = clock.instant();
        String signingKeyId = newKeyId(senderId, "signing");
        String encryptionKeyId = newKeyId(senderId, "encryption");

        keyManager.generateSigningKeyPair(signingKeyId);
        keyManager.generateEncryptionKeyPair(encryptionKeyId);

        CredentialRecord signingCredential = new CredentialRecord(
                signingKeyId, senderId, CredentialPurpose.SIGNING, CredentialStatus.ACTIVE, now, null, null);
        CredentialRecord encryptionCredential = new CredentialRecord(
                encryptionKeyId, senderId, CredentialPurpose.ENCRYPTION, CredentialStatus.ACTIVE, now, null, null);

        RegisteredSender sender = new RegisteredSender(
                senderId, category, SenderStatus.ACTIVE, now, null, null, signingKeyId, encryptionKeyId);
        registry.add(sender, List.of(signingCredential, encryptionCredential));

        audit(AuditEvents.KEY_GENERATED, senderId, senderId, AuditEvents.OUTCOME_ACCEPTED,
                Map.of("keyId", signingKeyId, "purpose", CredentialPurpose.SIGNING.name()));
        audit(AuditEvents.KEY_GENERATED, senderId, senderId, AuditEvents.OUTCOME_ACCEPTED,
                Map.of("keyId", encryptionKeyId, "purpose", CredentialPurpose.ENCRYPTION.name()));
        audit(AuditEvents.SENDER_REGISTERED, senderId, senderId, AuditEvents.OUTCOME_ACCEPTED,
                Map.of("category", category.name(), "status", SenderStatus.ACTIVE.name()));
        return sender;
    }

    /** Rotate both keys: new ACTIVE keys; old ACTIVE keys -> RETIRED with retiredAt; audit. */
    public void rotateKeys(String senderId) {
        RegisteredSender sender = requireActiveNotRevoked(senderId);
        Instant now = clock.instant();
        String oldSigning = sender.signingKeyId();
        String oldEncryption = sender.encryptionKeyId();
        String newSigning = newKeyId(senderId, "signing");
        String newEncryption = newKeyId(senderId, "encryption");

        keyManager.generateSigningKeyPair(newSigning);
        keyManager.generateEncryptionKeyPair(newEncryption);

        retireCredential(oldSigning, now);
        retireCredential(oldEncryption, now);

        registry.updateSender(sender.withSigningKeyId(newSigning).withEncryptionKeyId(newEncryption));

        // register new credentials
        addCredential(new CredentialRecord(newSigning, senderId, CredentialPurpose.SIGNING, CredentialStatus.ACTIVE, now, null, null));
        addCredential(new CredentialRecord(newEncryption, senderId, CredentialPurpose.ENCRYPTION, CredentialStatus.ACTIVE, now, null, null));

        audit(AuditEvents.KEY_ROTATED, senderId, senderId, AuditEvents.OUTCOME_ACCEPTED,
                Map.of("oldSigningKeyId", oldSigning, "newSigningKeyId", newSigning,
                        "oldEncryptionKeyId", oldEncryption, "newEncryptionKeyId", newEncryption));
    }

    /** Suspend an ACTIVE sender (rejects messages until reactivation). */
    public void suspendSender(String senderId) {
        RegisteredSender sender = requireSender(senderId);
        if (sender.status() == SenderStatus.REVOKED) {
            throw new RegistrationException("revoked sender cannot be suspended");
        }
        if (sender.status() == SenderStatus.SUSPENDED) {
            return; // idempotent
        }
        Instant now = clock.instant();
        registry.updateStatus(senderId, SenderStatus.SUSPENDED, now);
        audit(AuditEvents.SENDER_STATUS_CHANGED, senderId, senderId, AuditEvents.OUTCOME_ACCEPTED,
                Map.of("status", SenderStatus.SUSPENDED.name()));
    }

    /** Reactivate a SUSPENDED sender. Revoked senders cannot be reactivated; revoked credentials stay revoked. */
    public void reactivateSender(String senderId) {
        RegisteredSender sender = requireSender(senderId);
        if (sender.status() == SenderStatus.REVOKED) {
            throw new RegistrationException("revoked sender cannot be reactivated");
        }
        if (sender.status() == SenderStatus.ACTIVE) {
            return; // idempotent
        }
        registry.updateStatus(senderId, SenderStatus.ACTIVE, clock.instant());
        audit(AuditEvents.SENDER_STATUS_CHANGED, senderId, senderId, AuditEvents.OUTCOME_ACCEPTED,
                Map.of("status", SenderStatus.ACTIVE.name()));
    }

    /** Revoke a sender (terminal) and revoke all its credentials. */
    public void revokeSender(String senderId) {
        RegisteredSender sender = requireSender(senderId);
        if (sender.status() == SenderStatus.REVOKED) {
            return; // idempotent
        }
        Instant now = clock.instant();
        registry.updateStatus(senderId, SenderStatus.REVOKED, now);
        for (CredentialRecord c : registry.credentialsFor(senderId)) {
            if (c.status() != CredentialStatus.REVOKED) {
                registry.updateCredential(c.withStatus(CredentialStatus.REVOKED, c.retiredAt(), now));
                audit(AuditEvents.KEY_REVOKED, senderId, c.keyId(), AuditEvents.OUTCOME_ACCEPTED,
                        Map.of("keyId", c.keyId(), "purpose", c.purpose().name()));
            }
        }
        audit(AuditEvents.SENDER_STATUS_CHANGED, senderId, senderId, AuditEvents.OUTCOME_ACCEPTED,
                Map.of("status", SenderStatus.REVOKED.name()));
    }

    /** Revoke a single credential immediately (sender status unchanged). */
    public void revokeCredential(String keyId) {
        CredentialRecord c = registry.findCredential(keyId)
                .orElseThrow(() -> new RegistrationException("unknown credential key"));
        if (c.status() == CredentialStatus.REVOKED) {
            return; // idempotent
        }
        Instant now = clock.instant();
        registry.updateCredential(c.withStatus(CredentialStatus.REVOKED, c.retiredAt(), now));
        audit(AuditEvents.KEY_REVOKED, c.ownerSenderId(), keyId, AuditEvents.OUTCOME_ACCEPTED,
                Map.of("keyId", keyId, "purpose", c.purpose().name()));
    }

    public SenderRegistry registry() {
        return registry;
    }

    // ---- internals ----

    private RegisteredSender requireSender(String senderId) {
        if (senderId == null || senderId.isBlank()) {
            throw new RegistrationException("senderId must be non-blank");
        }
        Optional<RegisteredSender> sender = registry.findBySenderId(senderId);
        if (sender.isEmpty()) {
            throw new RegistrationException("unknown sender");
        }
        return sender.get();
    }

    private RegisteredSender requireActiveNotRevoked(String senderId) {
        RegisteredSender sender = requireSender(senderId);
        if (sender.status() == SenderStatus.REVOKED) {
            throw new RegistrationException("revoked sender cannot rotate keys");
        }
        return sender;
    }

    private void retireCredential(String keyId, Instant now) {
        registry.findCredential(keyId).ifPresent(c -> {
            if (c.status() == CredentialStatus.ACTIVE) {
                registry.updateCredential(c.withStatus(CredentialStatus.RETIRED, now, c.revokedAt()));
                audit(AuditEvents.KEY_RETIRED, c.ownerSenderId(), keyId, AuditEvents.OUTCOME_ACCEPTED,
                        Map.of("keyId", keyId, "purpose", c.purpose().name()));
            }
        });
    }

    private void addCredential(CredentialRecord credential) {
        registry.addCredential(credential);
    }

    private String newKeyId(String senderId, String purpose) {
        return senderId + ":" + purpose + ":" + random.randomId();
    }

    private void audit(String eventType, String actorId, String subjectId, String outcome, Map<String, String> details) {
        auditLogger.record(new AuditRecord(random.randomId(), clock.instant(), eventType, actorId, subjectId, outcome, details));
    }
}

