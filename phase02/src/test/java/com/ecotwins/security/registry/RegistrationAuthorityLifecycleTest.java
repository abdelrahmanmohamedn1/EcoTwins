package com.ecotwins.security.registry;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.domain.CredentialStatus;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.domain.SenderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationAuthorityLifecycleTest {

    @TempDir
    Path tempDir;

    @Test
    void activeSuspendedActiveTransition() {
        TestEnv env = new TestEnv(tempDir);
        env.register("s", SenderCategory.DRIVER);
        env.authority.suspendSender("s");
        assertEquals(SenderStatus.SUSPENDED, env.registry.findBySenderId("s").orElseThrow().status());
        env.authority.reactivateSender("s");
        assertEquals(SenderStatus.ACTIVE, env.registry.findBySenderId("s").orElseThrow().status());
    }

    @Test
    void activeRevokedTerminal() {
        TestEnv env = new TestEnv(tempDir);
        env.register("s", SenderCategory.DRIVER);
        env.authority.revokeSender("s");
        assertEquals(SenderStatus.REVOKED, env.registry.findBySenderId("s").orElseThrow().status());
        // cannot suspend / reactivate / rotate a revoked sender
        assertThrows(com.ecotwins.security.error.RegistrationException.class, () -> env.authority.suspendSender("s"));
        assertThrows(com.ecotwins.security.error.RegistrationException.class, () -> env.authority.reactivateSender("s"));
        assertThrows(com.ecotwins.security.error.RegistrationException.class, () -> env.authority.rotateKeys("s"));
    }

    @Test
    void rotationThenVerificationOfOldAndNewMessages() {
        TestEnv env = new TestEnv(tempDir);
        env.register("s", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("r", SenderCategory.ADMINISTRATOR);
        RegisteredSender before = env.registry.findBySenderId("s").orElseThrow();
        String oldKey = before.signingKeyId();
        Instant now = env.clock.instant();

        var oldMsg = env.messageSigner.sign("s", "r", com.ecotwins.security.domain.MessageType.SENSOR_READING,
                "a".getBytes(java.nio.charset.StandardCharsets.UTF_8), now, "old", oldKey);
        env.authority.rotateKeys("s");
        RegisteredSender after = env.registry.findBySenderId("s").orElseThrow();
        assertNotEquals(oldKey, after.signingKeyId());
        assertEquals(CredentialStatus.RETIRED, env.registry.findCredential(oldKey).orElseThrow().status());

        com.ecotwins.security.messaging.SenderAuthenticator auth =
                new com.ecotwins.security.messaging.SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        // old message (signed pre-rotation, ts<=retiredAt, within window) verifies
        assertEquals("s", auth.authenticate(oldMsg, now));
        // new message with new key verifies
        var newMsg = env.messageSigner.sign("s", "r", com.ecotwins.security.domain.MessageType.SENSOR_READING,
                "a".getBytes(java.nio.charset.StandardCharsets.UTF_8), now, "new", after.signingKeyId());
        assertEquals("s", auth.authenticate(newMsg, now));
    }

    @Test
    void auditRecordsForEveryTransition() {
        TestEnv env = new TestEnv(tempDir);
        env.register("s", SenderCategory.DRIVER);
        env.authority.suspendSender("s");
        env.authority.reactivateSender("s");
        env.authority.rotateKeys("s");
        env.authority.revokeSender("s");
        var events = env.audit.readAll();
        assertTrue(events.stream().anyMatch(e -> e.eventType().equals(com.ecotwins.security.audit.AuditEvents.SENDER_REGISTERED)));
        assertTrue(events.stream().filter(e -> e.eventType().equals(com.ecotwins.security.audit.AuditEvents.SENDER_STATUS_CHANGED)).count() >= 3);
        assertTrue(events.stream().anyMatch(e -> e.eventType().equals(com.ecotwins.security.audit.AuditEvents.KEY_ROTATED)));
        assertTrue(events.stream().anyMatch(e -> e.eventType().equals(com.ecotwins.security.audit.AuditEvents.KEY_RETIRED)));
        assertTrue(events.stream().anyMatch(e -> e.eventType().equals(com.ecotwins.security.audit.AuditEvents.KEY_REVOKED)));
    }
}
