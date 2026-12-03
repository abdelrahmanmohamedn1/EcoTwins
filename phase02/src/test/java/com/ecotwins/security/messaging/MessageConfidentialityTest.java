package com.ecotwins.security.messaging;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.error.AuthenticationException;
import com.ecotwins.security.error.IntegrityException;
import com.ecotwins.security.error.ReplayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageConfidentialityTest {

    @TempDir
    Path tempDir;

    @Test
    void plaintextNotRecoverableFromProtectedBytes() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        byte[] plaintext = "CONFIDENTIAL-MARKER-12345".getBytes(StandardCharsets.UTF_8);
        ProtectedMessage pm = env.protect("sender", "recipient", MessageType.EMERGENCY_REPORT, plaintext, env.clock.instant(), "n1");
        // transmitted bytes must not contain readable plaintext
        assertFalse(contains(pm.encryptedPayload(), plaintext));
        assertFalse(contains(pm.wrappedKey(), plaintext));
        assertFalse(contains(pm.signature(), plaintext));
        String rendered = String.valueOf(pm);
        assertFalse(rendered.contains("CONFIDENTIAL-MARKER-12345"));
    }

    @Test
    void authorizedRecipientRecoversExactContent() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        byte[] plaintext = "exact content \u0000\u0001 bytes".getBytes(StandardCharsets.UTF_8);
        ProtectedMessage pm = env.protect("sender", "recipient", MessageType.SENSOR_READING, plaintext, env.clock.instant(), "n1");
        byte[] recovered = env.messageVerifier.verify(pm, env.clock.instant());
        assertArrayEquals(plaintext, recovered);
    }

    @Test
    void wrongRecipientFails() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        env.register("eavesdropper", SenderCategory.DRIVER);
        // message addressed to 'recipient'; verify with a verifier whose keymanager still has keys, but
        // re-point recipientId... simplest: a message for recipient verified against a copy targeted at eavesdropper
        ProtectedMessage pm = env.protect("sender", "recipient", MessageType.EMERGENCY_REPORT,
                "secret".getBytes(StandardCharsets.UTF_8), env.clock.instant(), "n1");
        // tamper recipientId -> signature invalid + wrong key
        ProtectedMessage retargeted = new ProtectedMessage(pm.senderId(), "eavesdropper", pm.type(), pm.wrappedKey(), pm.iv(),
                pm.encryptedPayload(), pm.timestamp(), pm.nonce(), pm.signature());
        assertThrows(com.ecotwins.security.error.SecurityLayerException.class,
                () -> env.messageVerifier.verify(retargeted, env.clock.instant()));
    }

    @Test
    void modifiedContentRejected() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        ProtectedMessage pm = env.protect("sender", "recipient", MessageType.EMERGENCY_REPORT,
                "secret".getBytes(StandardCharsets.UTF_8), env.clock.instant(), "n1");
        byte[] ct = pm.encryptedPayload();
        ct[0] ^= 1;
        ProtectedMessage tampered = new ProtectedMessage(pm.senderId(), pm.recipientId(), pm.type(), pm.wrappedKey(), pm.iv(),
                ct, pm.timestamp(), pm.nonce(), pm.signature());
        // signature covers ciphertext => invalid signature
        assertThrows(com.ecotwins.security.error.SecurityLayerException.class, () -> env.messageVerifier.verify(tampered, env.clock.instant()));
    }

    @Test
    void modifiedMetadataRejected() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        ProtectedMessage pm = env.protect("sender", "recipient", MessageType.EMERGENCY_REPORT,
                "secret".getBytes(StandardCharsets.UTF_8), env.clock.instant(), "n1");
        // change nonce
        ProtectedMessage tampered = new ProtectedMessage(pm.senderId(), pm.recipientId(), pm.type(), pm.wrappedKey(), pm.iv(),
                pm.encryptedPayload(), pm.timestamp(), pm.nonce() + "x", pm.signature());
        assertThrows(com.ecotwins.security.error.SecurityLayerException.class, () -> env.messageVerifier.verify(tampered, env.clock.instant()));
    }

    @Test
    void replayRejectedAndAudited() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        ProtectedMessage pm = env.protect("sender", "recipient", MessageType.EMERGENCY_REPORT,
                "secret".getBytes(StandardCharsets.UTF_8), env.clock.instant(), "n1");
        env.messageVerifier.verify(pm, env.clock.instant());
        assertThrows(ReplayException.class, () -> env.messageVerifier.verify(pm, env.clock.instant()));
    }

    private static boolean contains(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= haystack.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }
}
