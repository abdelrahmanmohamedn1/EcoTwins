package com.ecotwins.security.decision;

import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.error.AuthenticationException;
import com.ecotwins.security.error.AuthorizationException;
import com.ecotwins.security.keys.KeyManager;
import com.ecotwins.security.registry.SenderRegistry;

import java.security.PrivateKey;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;

/**
 * Builds canonical bytes and signs an {@link AdministratorDecision} with the
 * Administrator's registered signing key (FR-023, FR-024). Timestamp + nonce required.
 */
public final class DecisionAuthenticator {

    private final SenderRegistry registry;
    private final KeyManager keyManager;
    private final SigningService signingService;
    private final SecureRandomProvider random;
    private final Clock clock;

    public DecisionAuthenticator(SenderRegistry registry, KeyManager keyManager, SigningService signingService) {
        this(registry, keyManager, signingService, new SecureRandomProvider(), Clock.systemUTC());
    }

    public DecisionAuthenticator(SenderRegistry registry, KeyManager keyManager, SigningService signingService,
                                 SecureRandomProvider random, Clock clock) {
        this.registry = registry;
        this.keyManager = keyManager;
        this.signingService = signingService;
        this.random = random;
        this.clock = clock;
    }

    /**
     * Create + sign a decision. {@code timestamp} must be non-null (missing timestamp rejected);
     * {@code nonce} may be null for a fresh one-time number (missing/blank nonce rejected otherwise).
     * Requires an ACTIVE registered Administrator with a resolvable signing key.
     */
    public AdministratorDecision signDecision(String administratorId, String decisionType, String subjectId,
                                              Map<String, String> attributes, Instant timestamp, String nonce) {
        if (timestamp == null) {
            throw new AuthenticationException("timestamp is required");
        }
        RegisteredSender admin = registry.findBySenderId(administratorId)
                .orElseThrow(() -> new AuthenticationException("unknown administrator"));
        if (admin.category() != SenderCategory.ADMINISTRATOR) {
            throw new AuthorizationException("signer is not an Administrator");
        }
        if (admin.status() != SenderStatus.ACTIVE) {
            throw new AuthenticationException("administrator not active");
        }
        String effectiveNonce = (nonce == null || nonce.isBlank()) ? random.randomId() : nonce;
        String decisionId = random.randomId();
        PrivateKey signingKey = keyManager.findPrivateKey(admin.signingKeyId())
                .orElseThrow(() -> new AuthenticationException("administrator signing key not found"));

        byte[] canonical = DecisionCanonical.unsignedBytes(decisionId, administratorId, decisionType, subjectId,
                attributes, timestamp, effectiveNonce);
        byte[] signature = signingService.sign(signingKey, canonical);
        return new AdministratorDecision(decisionId, administratorId, decisionType, subjectId, attributes,
                timestamp, effectiveNonce, signature);
    }

    /** Convenience using current time and a fresh nonce. */
    public AdministratorDecision signDecision(String administratorId, String decisionType, String subjectId,
                                              Map<String, String> attributes) {
        return signDecision(administratorId, decisionType, subjectId, attributes, clock.instant(), null);
    }
}

