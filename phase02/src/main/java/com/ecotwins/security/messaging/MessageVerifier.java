package com.ecotwins.security.messaging;

import com.ecotwins.security.audit.AuditEvents;
import com.ecotwins.security.audit.AuditLogger;
import com.ecotwins.security.config.SecurityConfig;
import com.ecotwins.security.crypto.EncryptedPayload;
import com.ecotwins.security.crypto.EncryptionService;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.domain.AuditRecord;
import com.ecotwins.security.domain.CredentialPurpose;
import com.ecotwins.security.domain.CredentialRecord;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.error.AuthenticationException;
import com.ecotwins.security.error.IntegrityException;
import com.ecotwins.security.error.ReplayException;
import com.ecotwins.security.error.SecurityLayerException;
import com.ecotwins.security.keys.KeyManager;
import com.ecotwins.security.registry.CredentialPolicy;
import com.ecotwins.security.registry.SenderRegistry;
import com.ecotwins.security.replay.ReplayGuard;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Verifies a {@link ProtectedMessage} end to end and returns decrypted plaintext (FR-012..FR-017, FR-018..FR-022, FR-029, T038, T043, T064).
 *
 * <p>Order (fail closed): active registered sender -> usable signing credential ->
 * Ed25519 signature over canonical envelope BEFORE decryption -> resolve recipient key ->
 * AES-256-GCM decryption + integrity -> freshness + replay check -> audit -> return plaintext.
 * Plaintext is never logged. Replay/freshness enforced by {@link ReplayGuard}.
 *
 * <p>Since a message does not name its key ids, signing verification tries every usable
 * signing credential owned by the sender, and decryption tries every usable recipient
 * encryption key. REVOKED keys are never used.
 */
public final class MessageVerifier {

    private final SenderRegistry registry;
    private final KeyManager keyManager;
    private final AuditLogger auditLogger;
    private final SigningService signingService;
    private final EncryptionService encryptionService;
    private final ReplayGuard replayGuard;
    private final Duration freshnessWindow;
    private final SecureRandomProvider random;
    private final Clock clock;

    public MessageVerifier(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger,
                           SigningService signingService, EncryptionService encryptionService,
                           ReplayGuard replayGuard, SecurityConfig config) {
        this(registry, keyManager, auditLogger, signingService, encryptionService, replayGuard,
                config.freshnessWindow(), new SecureRandomProvider(), Clock.systemUTC());
    }

    public MessageVerifier(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger,
                           SigningService signingService, EncryptionService encryptionService,
                           ReplayGuard replayGuard, Duration freshnessWindow,
                           SecureRandomProvider random, Clock clock) {
        this.registry = registry;
        this.keyManager = keyManager;
        this.auditLogger = auditLogger;
        this.signingService = signingService;
        this.encryptionService = encryptionService;
        this.replayGuard = replayGuard;
        this.freshnessWindow = freshnessWindow;
        this.random = random;
        this.clock = clock;
    }

    public byte[] verify(ProtectedMessage message) {
        return verify(message, clock.instant());
    }

    public byte[] verify(ProtectedMessage message, Instant now) {
        String actor = message == null ? null : message.senderId();
        try {
            byte[] plaintext = verifyInternal(message, now);
            audit(AuditEvents.MESSAGE_ACCEPTED, actor, message.recipientId(), AuditEvents.OUTCOME_ACCEPTED,
                    Map.of("type", message.type().name(), "nonce", message.nonce()));
            return plaintext;
        } catch (ReplayException e) {
            auditReject(actor, e.getMessage(), AuditEvents.REPLAY_REJECTED);
            throw e;
        } catch (IntegrityException e) {
            auditReject(actor, e.getMessage(), AuditEvents.INTEGRITY_REJECTED);
            throw e;
        } catch (AuthenticationException e) {
            auditReject(actor, e.getMessage(), AuditEvents.MESSAGE_REJECTED);
            throw e;
        } catch (SecurityLayerException e) {
            auditReject(actor, "security error", AuditEvents.MESSAGE_REJECTED);
            throw e;
        } catch (RuntimeException e) {
            auditReject(actor, "unexpected verification error", AuditEvents.MESSAGE_REJECTED);
            throw new SecurityLayerException("verification failed", e);
        }
    }

    private byte[] verifyInternal(ProtectedMessage message, Instant now) {
        if (message == null) {
            throw new AuthenticationException("message must not be null");
        }
        if (now == null) {
            throw new ReplayException("now required");
        }

        Optional<RegisteredSender> sender = registry.findBySenderId(message.senderId());
        if (CredentialPolicy.checkSenderActive(sender) != CredentialPolicy.CredentialVerdict.OK_ACTIVE) {
            throw new AuthenticationException("sender not active");
        }
        RegisteredSender s = sender.get();

        byte[] canonical = CanonicalMessages.protectedMessageBytes(
                message.type(), message.senderId(), message.recipientId(), message.wrappedKey(), message.iv(),
                message.encryptedPayload(), message.timestamp(), message.nonce());

        // ---- verify signature BEFORE decrypting; try usable signing credentials ----
        boolean signatureOk = false;
        for (CredentialRecord cred : signingCandidates(s)) {
            CredentialPolicy.CredentialVerdict verdict = CredentialPolicy.checkCredential(
                    Optional.of(cred), CredentialPurpose.SIGNING, message.timestamp(), now, freshnessWindow);
            if (!CredentialPolicy.isAccepted(verdict)) {
                continue;
            }
            PublicKey signingKey = keyManager.findPublicKey(cred.keyId()).orElse(null);
            if (signingKey != null && signingService.verify(signingKey, canonical, message.signature())) {
                signatureOk = true;
                break;
            }
        }
        if (!signatureOk) {
            throw new AuthenticationException("invalid envelope signature or no usable signing credential");
        }

        // ---- resolve recipient + decrypt; try usable recipient encryption keys ----
        Optional<RegisteredSender> recipientOpt = registry.findBySenderId(message.recipientId());
        if (recipientOpt.isEmpty()) {
            throw new AuthenticationException("recipient not registered");
        }
        RegisteredSender recipient = recipientOpt.get();
        byte[] plaintext = decryptWithAnyRecipientKey(message, recipient);

        // ---- freshness + replay (after signature verification, before success) ----
        replayGuard.checkAndRecord(message.senderId(), message.nonce(), message.timestamp(), now);
        return plaintext;
    }

    private byte[] decryptWithAnyRecipientKey(ProtectedMessage message, RegisteredSender recipient) {
        EncryptedPayload encrypted = new EncryptedPayload(message.wrappedKey(), message.iv(), message.encryptedPayload());
        // current encryption key first
        List<String> keyIds = new ArrayList<>();
        keyIds.add(recipient.encryptionKeyId());
        for (CredentialRecord c : registry.credentialsFor(recipient.senderId())) {
            if (c.purpose() == CredentialPurpose.ENCRYPTION && c.status() != com.ecotwins.security.domain.CredentialStatus.REVOKED
                    && !keyIds.contains(c.keyId())) {
                keyIds.add(c.keyId());
            }
        }
        for (String keyId : keyIds) {
            PrivateKey recipientKey = keyManager.findPrivateKey(keyId).orElse(null);
            if (recipientKey == null) {
                continue;
            }
            try {
                return encryptionService.decrypt(encrypted, recipientKey);
            } catch (RuntimeException e) {
                // try next key
            }
        }
        throw new IntegrityException("protected payload integrity check failed (no recipient key could decrypt)");
    }

    private List<CredentialRecord> signingCandidates(RegisteredSender sender) {
        List<CredentialRecord> out = new ArrayList<>();
        for (CredentialRecord c : registry.credentialsFor(sender.senderId())) {
            if (c.purpose() == CredentialPurpose.SIGNING) {
                out.add(c);
            }
        }
        if (out.stream().noneMatch(c -> c.keyId().equals(sender.signingKeyId()))) {
            registry.findCredential(sender.signingKeyId())
                    .filter(c -> c.purpose() == CredentialPurpose.SIGNING)
                    .ifPresent(out::add);
        }
        return out;
    }

    private void auditReject(String actor, String reason, String eventType) {
        try {
            auditLogger.record(new AuditRecord(random.randomId(), clock.instant(), eventType, actor, null,
                    AuditEvents.OUTCOME_REJECTED, Map.of("reason", reason == null ? "rejected" : reason)));
        } catch (RuntimeException ignored) {
        }
    }

    private void audit(String eventType, String actorId, String subjectId, String outcome, Map<String, String> details) {
        try {
            auditLogger.record(new AuditRecord(random.randomId(), clock.instant(), eventType, actorId, subjectId, outcome, details));
        } catch (RuntimeException auditFailure) {
            throw new SecurityLayerException("audit failed; rejecting", auditFailure);
        }
    }
}
