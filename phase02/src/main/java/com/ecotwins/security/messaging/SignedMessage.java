package com.ecotwins.security.messaging;

import com.ecotwins.security.domain.MessageType;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

/**
 * Signed (but not encrypted) message (FR-015). Byte arrays are defensively copied.
 *
 * @param senderId    authenticated sender identity
 * @param recipientId intended recipient
 * @param type        message kind
 * @param payload     opaque payload bytes (not logged)
 * @param timestamp   UTC timestamp
 * @param nonce       one-time number for replay protection
 * @param signature   Ed25519 signature over canonical bytes
 */
public record SignedMessage(
        String senderId,
        String recipientId,
        MessageType type,
        byte[] payload,
        Instant timestamp,
        String nonce,
        byte[] signature) {

    public SignedMessage {
        if (senderId == null || senderId.isBlank()) {
            throw new IllegalArgumentException("senderId must be non-blank");
        }
        if (recipientId == null || recipientId.isBlank()) {
            throw new IllegalArgumentException("recipientId must be non-blank");
        }
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(payload, "payload must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        if (nonce == null || nonce.isBlank()) {
            throw new IllegalArgumentException("nonce must be non-blank");
        }
        Objects.requireNonNull(signature, "signature must not be null");
        payload = payload.clone();
        signature = signature.clone();
    }

    @Override
    public byte[] payload() {
        return payload.clone();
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
        if (!(o instanceof SignedMessage other)) {
            return false;
        }
        return senderId.equals(other.senderId) && recipientId.equals(other.recipientId)
                && type == other.type && java.security.MessageDigest.isEqual(payload, other.payload)
                && timestamp.equals(other.timestamp) && nonce.equals(other.nonce)
                && java.security.MessageDigest.isEqual(signature, other.signature);
    }

    @Override
    public int hashCode() {
        int result = senderId.hashCode();
        result = 31 * result + recipientId.hashCode();
        result = 31 * result + type.hashCode();
        result = 31 * result + Arrays.hashCode(payload);
        result = 31 * result + timestamp.hashCode();
        result = 31 * result + nonce.hashCode();
        result = 31 * result + Arrays.hashCode(signature);
        return result;
    }
}
