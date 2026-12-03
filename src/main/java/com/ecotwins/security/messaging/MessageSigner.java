package com.ecotwins.security.messaging;

import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.error.AuthenticationException;
import com.ecotwins.security.keys.KeyManager;

import java.security.PrivateKey;
import java.time.Instant;

/**
 * Builds canonical, length-prefixed signing input and signs it with the sender's
 * Ed25519 signing key (FR-015). Depends on {@link KeyManager} to resolve keys.
 */
public final class MessageSigner {

    private final KeyManager keyManager;
    private final SigningService signingService;
    private final SecureRandomProvider random;

    public MessageSigner(KeyManager keyManager, SigningService signingService, SecureRandomProvider random) {
        this.keyManager = keyManager;
        this.signingService = signingService;
        this.random = random;
    }

    /** Canonical bytes for a signed message (exposed for verification/testing). */
    public static byte[] canonicalBytes(MessageType type, String senderId, String recipientId,
                                        Instant timestamp, String nonce, byte[] payload) {
        return CanonicalMessages.signedMessageBytes(type, senderId, recipientId, timestamp, nonce, payload);
    }

    /**
     * Sign a message. {@code nonce} may be null to generate a fresh one-time number;
     * {@code timestamp} must not be null. Returns a {@link SignedMessage}.
     */
    public SignedMessage sign(String senderId, String recipientId, MessageType type, byte[] payload,
                              Instant timestamp, String nonce, String signingKeyId) {
        if (timestamp == null) {
            throw new AuthenticationException("timestamp is required");
        }
        String effectiveNonce = (nonce == null || nonce.isBlank()) ? random.randomId() : nonce;
        PrivateKey signingKey = keyManager.findPrivateKey(signingKeyId)
                .orElseThrow(() -> new AuthenticationException("signing key not found"));
        byte[] canonical = CanonicalMessages.signedMessageBytes(type, senderId, recipientId, timestamp, effectiveNonce, payload);
        byte[] signature = signingService.sign(signingKey, canonical);
        return new SignedMessage(senderId, recipientId, type, payload, timestamp, effectiveNonce, signature);
    }
}
