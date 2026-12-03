package com.ecotwins.security.registry;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.domain.CredentialPurpose;
import com.ecotwins.security.domain.CredentialStatus;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.messaging.ProtectedMessage;
import com.ecotwins.security.messaging.SignedMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyRotationTest {

    @TempDir
    Path tempDir;

    @Test
    void rotationCreatesNewActiveKeysOldRetired() {
        TestEnv env = new TestEnv(tempDir);
        RegisteredSender s = env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        String oldSigning = s.signingKeyId();
        String oldEncryption = s.encryptionKeyId();

        env.authority.rotateKeys("sender");

        RegisteredSender after = env.registry.findBySenderId("sender").orElseThrow();
        assertNotEquals(oldSigning, after.signingKeyId());
        assertNotEquals(oldEncryption, after.encryptionKeyId());
        // old keys still present in key manager but credentials RETIRED
        assertTrue(env.keyManager.contains(oldSigning));
        assertEquals(CredentialStatus.RETIRED, env.registry.findCredential(oldSigning).orElseThrow().status());
        assertEquals(CredentialStatus.RETIRED, env.registry.findCredential(oldEncryption).orElseThrow().status());
        assertTrue(env.registry.findCredential(oldSigning).orElseThrow().retiredAt() != null);
        // new keys ACTIVE
        assertEquals(CredentialStatus.ACTIVE, env.registry.findCredential(after.signingKeyId()).orElseThrow().status());
        assertEquals(CredentialPurpose.SIGNING, env.registry.findCredential(after.signingKeyId()).orElseThrow().purpose());
        assertEquals(CredentialStatus.ACTIVE, env.registry.findCredential(after.encryptionKeyId()).orElseThrow().status());
        // audit
        assertTrue(env.audit.readAll().stream().anyMatch(r -> r.eventType().equals(com.ecotwins.security.audit.AuditEvents.KEY_ROTATED)));
    }

    @Test
    void messagesBeforeRetirementRemainVerifiableWithinFreshnessWindow() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        RegisteredSender sender = env.registry.findBySenderId("sender").orElseThrow();
        Instant now = env.clock.instant();
        byte[] payload = "pre-rotation".getBytes(StandardCharsets.UTF_8);

        // sign with OLD key at timestamp now (before retirement)
        SignedMessage msg = env.messageSigner.sign("sender", "recipient", MessageType.SENSOR_READING, payload, now, "n1", sender.signingKeyId());

        // rotate AFTER message created; old signing key becomes RETIRED with retiredAt=now-ish
        env.authority.rotateKeys("sender");

        // old-key-signed message verified within freshness window at a 'now' not after retiredAt
        // retiredAt is clock.instant() == now; message ts == now <= retiredAt. But signed (non-protected) test:
        com.ecotwins.security.messaging.SenderAuthenticator auth =
                new com.ecotwins.security.messaging.SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        String who = auth.authenticate(msg, now); // ts==now, retiredAt==now -> ok
        assertEquals("sender", who);
    }

    @Test
    void newMessagesMustUseNewKey() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        RegisteredSender sender = env.registry.findBySenderId("sender").orElseThrow();
        Instant now = env.clock.instant();
        env.authority.rotateKeys("sender");
        RegisteredSender after = env.registry.findBySenderId("sender").orElseThrow();

        // a message after retirement signed with OLD retired key (ts after retiredAt) must be rejected
        SignedMessage oldKeyMsg = env.messageSigner.sign("sender", "recipient", MessageType.SENSOR_READING,
                "x".getBytes(StandardCharsets.UTF_8), now.plusSeconds(1), "n2", sender.signingKeyId());
        com.ecotwins.security.messaging.SenderAuthenticator auth =
                new com.ecotwins.security.messaging.SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        assertThrows(com.ecotwins.security.error.AuthenticationException.class, () -> auth.authenticate(oldKeyMsg, now.plusSeconds(1)));

        // new message signed with NEW key verifies
        SignedMessage newKeyMsg = env.messageSigner.sign("sender", "recipient", MessageType.SENSOR_READING,
                "x".getBytes(StandardCharsets.UTF_8), now.plusSeconds(1), "n3", after.signingKeyId());
        assertEquals("sender", auth.authenticate(newKeyMsg, now.plusSeconds(1)));
    }

    @Test
    void protectedMessageRoundTripAfterRotation() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        Instant now = env.clock.instant();
        byte[] payload = "secret".getBytes(StandardCharsets.UTF_8);
        ProtectedMessage pm = env.protect("sender", "recipient", MessageType.EMERGENCY_REPORT, payload, now, "n1");
        env.authority.rotateKeys("sender"); // rotate sender signing key; old signing key RETIRED, ts==retiredAt
        // message signed with old key before retirement, verified within window
        byte[] out = env.messageVerifier.verify(pm, now);
        assertArrayEquals(payload, out);
    }
}
