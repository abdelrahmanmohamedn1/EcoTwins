package com.ecotwins.security.messaging;

import com.ecotwins.security.domain.MessageType;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

/**
 * Signed + encrypted message envelope (FR-012, FR-013, FR-014).
 *
 * @param senderId        sender identity
 * @param recipientId     intended recipient
 * @param type            message kind
 * @param wrappedKey      AES-256 content key wrapped with recipient RSA-2048 OAEP-SHA-256 public key
 * @param iv              12-byte AES-GCM IV
 * @param encryptedPayload AES-256-GCM ciphertext + 128-bit tag
 * @param timestamp       UTC timestamp
 * @param nonce           one-time number
 * @param signature       Ed25519 signature over the full canonical protected envelope
 */
public record ProtectedMessage(
        String senderId,
        String recipientId,
        MessageType type,
        byte[] wrappedKey,
        byte[] iv,
        byte[] encryptedPayload,
        Instant timestamp,
        String nonce,
        byte[] signature) {

    public ProtectedMessage {
        if (senderId == null || senderId.isBlank()) {
            throw new IllegalArgumentException("senderId must be non-blank");
        }
        if (recipientId == null || recipientId.isBlank()) {
            throw new IllegalArgumentException("recipientId must be non-blank");
        }
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(wrappedKey, "wrappedKey must not be null");
        Objects.requireNonNull(iv, "iv must not be null");
        Objects.requireNonNull(encryptedPayload, "encryptedPayload must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        if (nonce == null || nonce.isBlank()) {
            throw new IllegalArgumentException("nonce must be non-blank");
        }
        Objects.requireNonNull(signature, "signature must not be null");
        wrappedKey = wrappedKey.clone();
        iv = iv.clone();
        encryptedPayload = encryptedPayload.clone();
        signature = signature.clone();
    }

    @Override
    public byte[] wrappedKey() {
        return wrappedKey.clone();
    }

    @Override
    public byte[] iv() {
        return iv.clone();
    }

    @Override
    public byte[] encryptedPayload() {
        return encryptedPayload.clone();
    }

    @Override
    public byte[] signature() {
        return signature.clone();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProtectedMessage other)) {
            return false;
        }
        return senderId.equals(other.senderId) && recipientId.equals(other.recipientId) && type == other.type
                && java.security.MessageDigest.isEqual(wrappedKey, other.wrappedKey) && java.security.MessageDigest.isEqual(iv, other.iv)
                && java.security.MessageDigest.isEqual(encryptedPayload, other.encryptedPayload) && timestamp.equals(other.timestamp)
                && nonce.equals(other.nonce) && java.security.MessageDigest.isEqual(signature, other.signature);
    }

    @Override
    public int hashCode() {
        int r = senderId.hashCode();
        r = 31 * r + recipientId.hashCode();
        r = 31 * r + type.hashCode();
        r = 31 * r + Arrays.hashCode(wrappedKey);
        r = 31 * r + Arrays.hashCode(iv);
        r = 31 * r + Arrays.hashCode(encryptedPayload);
        r = 31 * r + timestamp.hashCode();
        r = 31 * r + nonce.hashCode();
        r = 31 * r + Arrays.hashCode(signature);
        return r;
    }
}
