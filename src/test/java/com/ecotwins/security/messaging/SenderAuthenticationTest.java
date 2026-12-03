package com.ecotwins.security.messaging;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.error.AuthenticationException;
import com.ecotwins.security.messaging.SenderAuthenticator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.KeyPair;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SenderAuthenticationTest {

    @TempDir
    Path tempDir;

    private final byte[] payload = "hello".getBytes(StandardCharsets.UTF_8);

    @Test
    void validSignatureAcceptedAndIdentityReturned() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        SenderAuthenticator auth = new SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        SignedMessage msg = env.sign("sender", "recipient", MessageType.EMERGENCY_REPORT, payload, env.clock.instant(), "n1");
        // recipient need not be registered for signed (non-protected) auth
        String who = auth.authenticate(msg, env.clock.instant());
        assertEquals("sender", who);
    }

    @Test
    void alteredPayloadRejected() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        SenderAuthenticator auth = new SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        SignedMessage msg = env.sign("sender", "recipient", MessageType.SENSOR_READING, payload, env.clock.instant(), "n1");
        SignedMessage tampered = new SignedMessage(msg.senderId(), msg.recipientId(), msg.type(),
                "tampered".getBytes(StandardCharsets.UTF_8), msg.timestamp(), msg.nonce(), msg.signature());
        assertThrows(AuthenticationException.class, () -> auth.authenticate(tampered, env.clock.instant()));
    }

    @Test
    void signatureByDifferentKeyRejected() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        SenderAuthenticator auth = new SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        // attacker signs with own key but claims to be sender
        KeyPair attacker = env.signingService.generateKeyPair();
        byte[] canonical = CanonicalMessages.signedMessageBytes(MessageType.EMERGENCY_REPORT, "sender", "recipient",
                env.clock.instant(), "n1", payload);
        byte[] sig = new SigningService().sign(attacker.getPrivate(), canonical);
        SignedMessage forged = new SignedMessage("sender", "recipient", MessageType.EMERGENCY_REPORT, payload,
                env.clock.instant(), "n1", sig);
        assertThrows(AuthenticationException.class, () -> auth.authenticate(forged, env.clock.instant()));
    }

    @Test
    void unregisteredSenderRejected() {
        TestEnv env = new TestEnv(tempDir);
        SenderAuthenticator auth = new SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        // build a message signed by an unregistered key
        KeyPair kp = env.signingService.generateKeyPair();
        byte[] canonical = CanonicalMessages.signedMessageBytes(MessageType.EMERGENCY_REPORT, "ghost", "recipient",
                env.clock.instant(), "n1", payload);
        byte[] sig = env.signingService.sign(kp.getPrivate(), canonical);
        SignedMessage msg = new SignedMessage("ghost", "recipient", MessageType.EMERGENCY_REPORT, payload, env.clock.instant(), "n1", sig);
        assertThrows(AuthenticationException.class, () -> auth.authenticate(msg, env.clock.instant()));
    }

    @Test
    void suspendedAndRevokedSendersRejected() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        SenderAuthenticator auth = new SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);

        env.registry.updateStatus("sender", SenderStatus.SUSPENDED, env.clock.instant());
        SignedMessage msg = env.sign("sender", "recipient", MessageType.EMERGENCY_REPORT, payload, env.clock.instant(), "n1");
        assertThrows(AuthenticationException.class, () -> auth.authenticate(msg, env.clock.instant()));

        env.registry.updateStatus("sender", SenderStatus.REVOKED, env.clock.instant());
        assertThrows(AuthenticationException.class, () -> auth.authenticate(msg, env.clock.instant()));
    }

    @Test
    void acceptsAndRejectsAreAudited() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        SenderAuthenticator auth = new SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        SignedMessage msg = env.sign("sender", "recipient", MessageType.EMERGENCY_REPORT, payload, env.clock.instant(), "n1");
        auth.authenticate(msg, env.clock.instant());
        // a forged variant is rejected
        SignedMessage forged = new SignedMessage(msg.senderId(), msg.recipientId(), msg.type(),
                "x".getBytes(StandardCharsets.UTF_8), msg.timestamp(), msg.nonce(), msg.signature());
        assertThrows(AuthenticationException.class, () -> auth.authenticate(forged, env.clock.instant()));
        var events = env.audit.readAll();
        org.junit.jupiter.api.Assertions.assertTrue(events.stream().anyMatch(r -> r.eventType().equals(com.ecotwins.security.audit.AuditEvents.MESSAGE_ACCEPTED)));
        org.junit.jupiter.api.Assertions.assertTrue(events.stream().anyMatch(r -> r.eventType().equals(com.ecotwins.security.audit.AuditEvents.MESSAGE_REJECTED)));
    }
}
