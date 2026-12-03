package com.ecotwins.security.messaging;

import com.ecotwins.security.audit.AuditEvents;
import com.ecotwins.security.audit.AuditLogger;
import com.ecotwins.security.config.SecurityConfig;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.domain.AuditRecord;
import com.ecotwins.security.domain.CredentialPurpose;
import com.ecotwins.security.domain.CredentialRecord;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.error.AuthenticationException;
import com.ecotwins.security.keys.KeyManager;
import com.ecotwins.security.registry.CredentialPolicy;
import com.ecotwins.security.registry.SenderRegistry;

import java.security.PublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Verifies sender identity, active status, a usable signing credential, and Ed25519
 * signature over canonical bytes; fails closed; audits accept/reject (FR-015, FR-016, FR-029, T033, T064).
 * Authenticity is not proof an incident occurred (FR-017).
 *
 * <p>Since a message does not name its key id, verification tries every signing credential
 * owned by the sender that passes {@link CredentialPolicy} (ACTIVE, or RETIRED within policy).
 * REVOKED credentials are never used. The sender's current signing key id is always included.
 */
public final class SenderAuthenticator {

    private final SenderRegistry registry;
    private final KeyManager keyManager;
    private final AuditLogger auditLogger;
    private final SigningService signingService;
    private final Duration freshnessWindow;
    private final SecureRandomProvider random;
    private final Clock clock;

    public SenderAuthenticator(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger,
                               SigningService signingService, SecurityConfig config) {
        this(registry, keyManager, auditLogger, signingService, config.freshnessWindow(),
                new SecureRandomProvider(), Clock.systemUTC());
    }

    public SenderAuthenticator(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger,
                               SigningService signingService, Duration freshnessWindow,
                               SecureRandomProvider random, Clock clock) {
        this.registry = registry;
        this.keyManager = keyManager;
        this.auditLogger = auditLogger;
        this.signingService = signingService;
        this.freshnessWindow = freshnessWindow;
        this.random = random;
        this.clock = clock;
    }

    public String authenticate(SignedMessage message) {
        return authenticate(message, clock.instant());
    }

    public String authenticate(SignedMessage message, Instant now) {
        String actor = message == null ? null : message.senderId();
        try {
            if (message == null) {
                throw new AuthenticationException("message must not be null");
            }
            verifyAuthenticated(message, now);
            audit(AuditEvents.MESSAGE_ACCEPTED, actor, message.recipientId(), AuditEvents.OUTCOME_ACCEPTED,
                    Map.of("type", message.type().name(), "nonce", safe(message.nonce())));
            return message.senderId();
        } catch (AuthenticationException e) {
            auditReject(actor, e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            auditReject(actor, "unexpected verification error");
            throw new AuthenticationException("authentication failed", e);
        }
    }

    private void verifyAuthenticated(SignedMessage message, Instant now) {
        Optional<RegisteredSender> sender = registry.findBySenderId(message.senderId());
        if (CredentialPolicy.checkSenderActive(sender) != CredentialPolicy.CredentialVerdict.OK_ACTIVE) {
            throw new AuthenticationException("sender not active");
        }
        RegisteredSender s = sender.get();

        byte[] canonical = CanonicalMessages.signedMessageBytes(
                message.type(), message.senderId(), message.recipientId(), message.timestamp(), message.nonce(), message.payload());

        for (CredentialRecord cred : signingCandidates(s)) {
            CredentialPolicy.CredentialVerdict verdict = CredentialPolicy.checkCredential(
                    Optional.of(cred), CredentialPurpose.SIGNING, message.timestamp(), now, freshnessWindow);
            if (!CredentialPolicy.isAccepted(verdict)) {
                continue;
            }
            PublicKey signingKey = keyManager.findPublicKey(cred.keyId()).orElse(null);
            if (signingKey != null && signingService.verify(signingKey, canonical, message.signature())) {
                return; // authenticated
            }
        }
        throw new AuthenticationException("no usable signing credential or invalid signature");
    }

    private List<CredentialRecord> signingCandidates(RegisteredSender sender) {
        List<CredentialRecord> out = new ArrayList<>();
        for (CredentialRecord c : registry.credentialsFor(sender.senderId())) {
            if (c.purpose() == CredentialPurpose.SIGNING) {
                out.add(c);
            }
        }
        // ensure current key id is considered even if registry credential list is incomplete
        if (out.stream().noneMatch(c -> c.keyId().equals(sender.signingKeyId()))) {
            registry.findCredential(sender.signingKeyId())
                    .filter(c -> c.purpose() == CredentialPurpose.SIGNING)
                    .ifPresent(out::add);
        }
        return out;
    }

    private void auditReject(String actor, String reason) {
        audit(AuditEvents.MESSAGE_REJECTED, actor, null, AuditEvents.OUTCOME_REJECTED,
                Map.of("reason", reason == null ? "rejected" : reason));
    }

    private void audit(String eventType, String actorId, String subjectId, String outcome, Map<String, String> details) {
        try {
            auditLogger.record(new AuditRecord(random.randomId(), clock.instant(), eventType, actorId, subjectId, outcome, details));
        } catch (RuntimeException auditFailure) {
            if (AuditEvents.OUTCOME_ACCEPTED.equals(outcome)) {
                throw new AuthenticationException("audit failed; rejecting", auditFailure);
            }
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
