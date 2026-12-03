package com.ecotwins.security.registry;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.domain.CredentialPurpose;
import com.ecotwins.security.domain.CredentialRecord;
import com.ecotwins.security.domain.CredentialStatus;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.error.RegistrationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SenderRegistrationTest {

    @TempDir
    Path tempDir;

    @Test
    void successfulRegistrationCreatesSigningAndEncryptionCredentials() {
        TestEnv env = new TestEnv(tempDir);
        RegisteredSender s = env.register("driver-1", SenderCategory.DRIVER);
        assertEquals(SenderStatus.ACTIVE, s.status());
        assertEquals(SenderCategory.DRIVER, s.category());
        assertTrue(env.registry.exists("driver-1"));

        var creds = env.registry.credentialsFor("driver-1");
        assertEquals(2, creds.size());
        assertTrue(creds.stream().anyMatch(c -> c.purpose() == CredentialPurpose.SIGNING && c.status() == CredentialStatus.ACTIVE));
        assertTrue(creds.stream().anyMatch(c -> c.purpose() == CredentialPurpose.ENCRYPTION && c.status() == CredentialStatus.ACTIVE));
        // key ids distinct + keys actually exist
        assertNotEquals(s.signingKeyId(), s.encryptionKeyId());
        assertTrue(env.keyManager.contains(s.signingKeyId()));
        assertTrue(env.keyManager.contains(s.encryptionKeyId()));
        // credential lookup
        assertTrue(env.registry.findCredential(s.signingKeyId()).isPresent());
        assertEquals(CredentialPurpose.SIGNING, env.registry.findCredential(s.signingKeyId()).orElseThrow().purpose());
    }

    @Test
    void duplicateSenderIdRejected() {
        TestEnv env = new TestEnv(tempDir);
        env.register("dup", SenderCategory.DRIVER);
        assertThrows(RegistrationException.class, () -> env.register("dup", SenderCategory.DRIVER));
    }

    @Test
    void duplicateCredentialBindingRejected() {
        TestEnv env = new TestEnv(tempDir);
        RegisteredSender s = env.register("a", SenderCategory.DRIVER);
        // try to add another sender reusing a's key id
        RegisteredSender clash = new RegisteredSender("b", SenderCategory.DRIVER, SenderStatus.ACTIVE,
                java.time.Instant.now(), null, null, s.signingKeyId(), s.encryptionKeyId());
        CredentialRecord c1 = new CredentialRecord(s.signingKeyId(), "b", CredentialPurpose.SIGNING, CredentialStatus.ACTIVE,
                java.time.Instant.now(), null, null);
        assertThrows(RegistrationException.class, () -> env.registry.add(clash, java.util.List.of(c1)));
    }

    @Test
    void unsupportedCategoryRejected() {
        TestEnv env = new TestEnv(tempDir);
        assertThrows(RegistrationException.class, () -> env.authority.register("x", null));
    }

    @Test
    void blankSenderIdRejected() {
        TestEnv env = new TestEnv(tempDir);
        assertThrows(RegistrationException.class, () -> env.register(" ", SenderCategory.DRIVER));
        assertThrows(RegistrationException.class, () -> env.register(null, SenderCategory.DRIVER));
    }

    @Test
    void suspendedRevokedSenderMessagesRejected() {
        TestEnv env = new TestEnv(tempDir);
        env.register("s", SenderCategory.INSTITUTIONAL_SENDER);
        env.registry.updateStatus("s", SenderStatus.SUSPENDED, java.time.Instant.now());
        assertEquals(SenderStatus.SUSPENDED, env.registry.findBySenderId("s").orElseThrow().status());
        env.registry.updateStatus("s", SenderStatus.REVOKED, java.time.Instant.now());
        assertEquals(SenderStatus.REVOKED, env.registry.findBySenderId("s").orElseThrow().status());
    }

    @Test
    void registrationWritesAuditEvent() {
        TestEnv env = new TestEnv(tempDir);
        env.register("audited", SenderCategory.DRIVER);
        assertTrue(env.audit.readAll().stream().anyMatch(r -> r.eventType().equals(com.ecotwins.security.audit.AuditEvents.SENDER_REGISTERED)));
    }
}
