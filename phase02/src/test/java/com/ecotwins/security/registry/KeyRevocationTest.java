package com.ecotwins.security.registry;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.domain.CredentialStatus;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.error.AuthenticationException;
import com.ecotwins.security.error.RegistrationException;
import com.ecotwins.security.messaging.SenderAuthenticator;
import com.ecotwins.security.messaging.SignedMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyRevocationTest {

    @TempDir
    Path tempDir;

    @Test
    void revokedSenderRejected() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        env.authority.revokeSender("sender");
        assertEquals(SenderStatus.REVOKED, env.registry.findBySenderId("sender").orElseThrow().status());
        SenderAuthenticator auth = new SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        // build a validly-signed message; sender revoked => rejected. Sign while active key still in keymanager.
        RegisteredSender s = env.registry.findBySenderId("sender").orElseThrow();
        Instant now = env.clock.instant();
        byte[] canonical = com.ecotwins.security.messaging.CanonicalMessages.signedMessageBytes(
                MessageType.EMERGENCY_REPORT, "sender", "r", now, "n1", "x".getBytes(StandardCharsets.UTF_8));
        byte[] sig = env.signingService.sign(env.keyManager.findPrivateKey(s.signingKeyId()).orElseThrow(), canonical);
        SignedMessage msg = new SignedMessage("sender", "r", MessageType.EMERGENCY_REPORT, "x".getBytes(StandardCharsets.UTF_8), now, "n1", sig);
        assertThrows(AuthenticationException.class, () -> auth.authenticate(msg, now));
    }

    @Test
    void revokedCredentialRejectedImmediately() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        RegisteredSender s = env.registry.findBySenderId("sender").orElseThrow();
        Instant now = env.clock.instant();
        // create validly signed message BEFORE revocation
        SignedMessage msg = env.sign("sender", "r", MessageType.EMERGENCY_REPORT, "x".getBytes(StandardCharsets.UTF_8), now, "n1");
        // revoke just the signing credential (sender stays ACTIVE)
        env.authority.revokeCredential(s.signingKeyId());
        assertEquals(CredentialStatus.REVOKED, env.registry.findCredential(s.signingKeyId()).orElseThrow().status());
        assertEquals(SenderStatus.ACTIVE, env.registry.findBySenderId("sender").orElseThrow().status());
        SenderAuthenticator auth = new SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        assertThrows(AuthenticationException.class, () -> auth.authenticate(msg, now));
    }

    @Test
    void suspensionRejectsUntilReactivation() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        SenderAuthenticator auth = new SenderAuthenticator(env.registry, env.keyManager, env.audit, env.signingService, env.config);
        Instant now = env.clock.instant();

        env.authority.suspendSender("sender");
        SignedMessage msg = env.sign("sender", "r", MessageType.EMERGENCY_REPORT, "x".getBytes(StandardCharsets.UTF_8), now, "n1");
        assertThrows(AuthenticationException.class, () -> auth.authenticate(msg, now));

        env.authority.reactivateSender("sender");
        assertEquals(SenderStatus.ACTIVE, env.registry.findBySenderId("sender").orElseThrow().status());
        SignedMessage msg2 = env.sign("sender", "r", MessageType.EMERGENCY_REPORT, "x".getBytes(StandardCharsets.UTF_8), now, "n2");
        assertEquals("sender", auth.authenticate(msg2, now));
    }

    @Test
    void revokedSenderCannotBeSilentlyReactivated() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        RegisteredSender s = env.registry.findBySenderId("sender").orElseThrow();
        String keyId = s.signingKeyId();
        env.authority.revokeSender("sender");
        assertThrows(RegistrationException.class, () -> env.authority.reactivateSender("sender"));
        assertEquals(SenderStatus.REVOKED, env.registry.findBySenderId("sender").orElseThrow().status());
        // revoked credential not revived
        assertEquals(CredentialStatus.REVOKED, env.registry.findCredential(keyId).orElseThrow().status());
    }

    @Test
    void reactivationDoesNotReviveRevokedCredentials() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.DRIVER);
        RegisteredSender s = env.registry.findBySenderId("sender").orElseThrow();
        String signingKeyId = s.signingKeyId();
        // revoke just signing credential, then suspend+reactivate sender
        env.authority.revokeCredential(signingKeyId);
        env.authority.suspendSender("sender");
        env.authority.reactivateSender("sender");
        assertEquals(CredentialStatus.REVOKED, env.registry.findCredential(signingKeyId).orElseThrow().status());
        assertTrue(env.registry.findCredential(signingKeyId).orElseThrow().status() == CredentialStatus.REVOKED);
    }
}
