package com.ecotwins.security.messaging;

import com.ecotwins.security.crypto.EncryptedPayload;
import com.ecotwins.security.crypto.EncryptionService;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.error.AuthenticationException;
import com.ecotwins.security.error.SecurityLayerException;
import com.ecotwins.security.keys.KeyManager;
import com.ecotwins.security.registry.SenderRegistry;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.Instant;
import java.util.Objects;

/**
 * Encrypts a payload for a registered recipient, signs the full protected envelope
 * with the sender's Ed25519 key, and returns a {@link ProtectedMessage} (FR-012, FR-013, FR-015).
 */
public final class MessageProtector {

    private final SenderRegistry registry;
    private final KeyManager keyManager;
    private final SigningService signingService;
    private final EncryptionService encryptionService;
    private final SecureRandomProvider random;

    public MessageProtector(SenderRegistry registry, KeyManager keyManager, SigningService signingService,
                            EncryptionService encryptionService, SecureRandomProvider random) {
        this.registry = registry;
        this.keyManager = keyManager;
        this.signingService = signingService;
        this.encryptionService = encryptionService;
        this.random = random;
    }

    /** Protect with current time and a fresh nonce. */
    public ProtectedMessage protect(String senderId, String recipientId, MessageType type, byte[] payload) {
        return protect(senderId, recipientId, type, payload, Instant.now(), null);
    }

    /**
     * Build a signed + encrypted envelope. {@code nonce} may be null for a fresh one-time number.
     * Requires active registered sender + recipient and resolvable keys; fails closed.
     */
    public ProtectedMessage protect(String senderId, String recipientId, MessageType type, byte[] payload,
                                    Instant timestamp, String nonce) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(payload, "payload must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");

        RegisteredSender sender = requireActiveSender(senderId);
        RegisteredSender recipient = registry.findBySenderId(recipientId)
                .orElseThrow(() -> new AuthenticationException("recipient not registered"));
        if (recipient.status() != SenderStatus.ACTIVE) {
            throw new AuthenticationException("recipient not active");
        }

        PrivateKey senderSigningKey = keyManager.findPrivateKey(sender.signingKeyId())
                .orElseThrow(() -> new SecurityLayerException("sender signing key not found"));
        PublicKey recipientEncryptionKey = keyManager.findPublicKey(recipient.encryptionKeyId())
                .orElseThrow(() -> new SecurityLayerException("recipient encryption key not found"));

        EncryptedPayload encrypted = encryptionService.encrypt(payload, recipientEncryptionKey);
        String effectiveNonce = (nonce == null || nonce.isBlank()) ? random.randomId() : nonce;

        byte[] canonical = CanonicalMessages.protectedMessageBytes(
                type, senderId, recipientId, encrypted.wrappedKey(), encrypted.iv(), encrypted.ciphertext(),
                timestamp, effectiveNonce);
        byte[] signature = signingService.sign(senderSigningKey, canonical);

        return new ProtectedMessage(senderId, recipientId, type, encrypted.wrappedKey(), encrypted.iv(),
                encrypted.ciphertext(), timestamp, effectiveNonce, signature);
    }

    private RegisteredSender requireActiveSender(String senderId) {
        RegisteredSender sender = registry.findBySenderId(senderId)
                .orElseThrow(() -> new AuthenticationException("sender not registered"));
        if (sender.status() != SenderStatus.ACTIVE) {
            throw new AuthenticationException("sender not active");
        }
        return sender;
    }
}
