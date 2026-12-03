package com.ecotwins.security.messaging;

import com.ecotwins.security.crypto.CanonicalEncoder;
import com.ecotwins.security.domain.MessageType;

import java.time.Instant;

/** Canonical, length-prefixed signing-input builders shared by signers and verifiers (FR-015, FR-032). */
public final class CanonicalMessages {

    /** Domain separation for signed messages. */
    public static final String SIGNED_MESSAGE_CONTEXT = "EcoTwins/SignedMessage/v1";
    /** Domain separation for protected messages. */
    public static final String PROTECTED_MESSAGE_CONTEXT = "EcoTwins/ProtectedMessage/v1";

    private CanonicalMessages() {
    }

    /** Canonical bytes for a {@link SignedMessage} (everything except the signature). */
    public static byte[] signedMessageBytes(MessageType type, String senderId, String recipientId,
                                            Instant timestamp, String nonce, byte[] payload) {
        CanonicalEncoder enc = new CanonicalEncoder();
        enc.addString(SIGNED_MESSAGE_CONTEXT);
        enc.addString(type.name());
        enc.addString(senderId);
        enc.addString(recipientId);
        enc.addLong(timestamp.toEpochMilli());
        enc.addString(nonce);
        enc.addBytes(payload);
        return enc.toByteArray();
    }

    /** Canonical bytes for a protected envelope (everything except the signature). */
    public static byte[] protectedMessageBytes(MessageType type, String senderId, String recipientId,
                                               byte[] wrappedKey, byte[] iv, byte[] encryptedPayload,
                                               Instant timestamp, String nonce) {
        CanonicalEncoder enc = new CanonicalEncoder();
        enc.addString(PROTECTED_MESSAGE_CONTEXT);
        enc.addString(type.name());
        enc.addString(senderId);
        enc.addString(recipientId);
        enc.addBytes(wrappedKey);
        enc.addBytes(iv);
        enc.addBytes(encryptedPayload);
        enc.addLong(timestamp.toEpochMilli());
        enc.addString(nonce);
        return enc.toByteArray();
    }
}
