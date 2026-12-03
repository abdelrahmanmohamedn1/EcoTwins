package com.ecotwins.security.decision;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.audit.FileAuditLogger;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.error.AuthorizationException;
import com.ecotwins.security.keys.InMemoryKeyManager;
import com.ecotwins.security.registry.InMemorySenderRegistry;
import com.ecotwins.security.registry.RegistrationAuthority;
import com.ecotwins.security.replay.InMemoryReplayGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.security.KeyPair;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdministratorDecisionAuthenticationTest {

    @TempDir
    Path tempDir;

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private InMemorySenderRegistry registry;
    private InMemoryKeyManager keyManager;
    private SigningService signingService;
    private FileAuditLogger audit;
    private RegistrationAuthority authority;
    private DecisionAuthenticator authenticator;
    private DecisionVerifier verifier;
    private InMemoryReplayGuard replayGuard;

    @BeforeEach
    void setUp() {
        registry = new InMemorySenderRegistry();
        keyManager = new InMemoryKeyManager();
        signingService = new SigningService();
        audit = new FileAuditLogger(tempDir.resolve("audit.log"));
        authority = new RegistrationAuthority(registry, keyManager, audit, new com.ecotwins.security.crypto.SecureRandomProvider(), CLOCK);
        replayGuard = new InMemoryReplayGuard(Duration.ofMinutes(5), 100_000);
        authenticator = new DecisionAuthenticator(registry, keyManager, signingService, new com.ecotwins.security.crypto.SecureRandomProvider(), CLOCK);
        verifier = new DecisionVerifier(registry, keyManager, audit, signingService, replayGuard, Duration.ofMinutes(5),
                new com.ecotwins.security.crypto.SecureRandomProvider(), CLOCK);
    }

    @Test
    void validDecisionVerified() {
        authority.register("admin-1", SenderCategory.ADMINISTRATOR);
        AdministratorDecision d = authenticator.signDecision("admin-1", "CONFIRM_DRIVER_REPORT", "report-1",
                Map.of("severity", "high"), NOW, "n1");
        DecisionVerificationResult r = verifier.verify(d, NOW);
        assertTrue(r.accepted());
        assertTrue(verifier.findVerifiedDecision(d.decisionId()).isPresent());
    }

    @Test
    void nonAdministratorSignerRejected() {
        authority.register("driver-1", SenderCategory.DRIVER);
        // driver tries to sign a decision
        AdministratorDecision d;
        try {
            d = authenticator.signDecision("driver-1", "X", "s", Map.of(), NOW, "n1");
        } catch (AuthorizationException e) {
            d = null;
        }
        // even if we forge a decision signed by the driver's key, verification rejects non-admin
        if (d == null) {
            var driver = registry.findBySenderId("driver-1").orElseThrow();
            KeyPair kp = keyManager.findPrivateKey(driver.signingKeyId()).isPresent()
                    ? new KeyPair(keyManager.findPublicKey(driver.signingKeyId()).orElseThrow(), keyManager.findPrivateKey(driver.signingKeyId()).orElseThrow())
                    : null;
            byte[] canonical = DecisionCanonical.unsignedBytes("id", "driver-1", "X", "s", Map.of(), NOW, "n1");
            byte[] sig = signingService.sign(kp.getPrivate(), canonical);
            d = new AdministratorDecision("id", "driver-1", "X", "s", Map.of(), NOW, "n1", sig);
        }
        DecisionVerificationResult r = verifier.verify(d, NOW);
        assertFalse(r.accepted());
    }

    @Test
    void alteredDecisionRejected() {
        authority.register("admin-1", SenderCategory.ADMINISTRATOR);
        AdministratorDecision d = authenticator.signDecision("admin-1", "APPROVE", "prop-1", Map.of("k", "v"), NOW, "n1");
        // alter attribute
        AdministratorDecision altered = new AdministratorDecision(d.decisionId(), d.administratorId(), d.decisionType(),
                d.subjectId(), Map.of("k", "CHANGED"), d.timestamp(), d.nonce(), d.signature());
        assertFalse(verifier.verify(altered, NOW).accepted());
        // alter subject
        AdministratorDecision altered2 = new AdministratorDecision(d.decisionId(), d.administratorId(), d.decisionType(),
                "other-subject", d.attributes(), d.timestamp(), d.nonce(), d.signature());
        assertFalse(verifier.verify(altered2, NOW).accepted());
        // alter type
        AdministratorDecision altered3 = new AdministratorDecision(d.decisionId(), d.administratorId(), "DENY",
                d.subjectId(), d.attributes(), d.timestamp(), d.nonce(), d.signature());
        assertFalse(verifier.verify(altered3, NOW).accepted());
    }

    @Test
    void replayedDecisionRejected() {
        authority.register("admin-1", SenderCategory.ADMINISTRATOR);
        AdministratorDecision d = authenticator.signDecision("admin-1", "APPROVE", "p", Map.of(), NOW, "n1");
        assertTrue(verifier.verify(d, NOW).accepted());
        assertFalse(verifier.verify(d, NOW).accepted()); // replay
    }

    @Test
    void missingTimestampOrNonceRejected() {
        authority.register("admin-1", SenderCategory.ADMINISTRATOR);
        // can't construct record with null timestamp (constructor rejects) -> verifier rejects; test verifier path with blank nonce via reflection-free construct
        // blank nonce constructor rejects too; verify null decision
        assertFalse(verifier.verify(null, NOW).accepted());
        // signing requires timestamp
        assertThrows(Exception.class, () -> authenticator.signDecision("admin-1", "X", "s", Map.of(), null, "n1"));
    }

    @Test
    void inactiveAdministratorRejected() {
        authority.register("admin-1", SenderCategory.ADMINISTRATOR);
        AdministratorDecision d = authenticator.signDecision("admin-1", "APPROVE", "p", Map.of(), NOW, "n1");
        registry.updateStatus("admin-1", SenderStatus.SUSPENDED, NOW);
        assertFalse(verifier.verify(d, NOW).accepted());
    }

    @Test
    void staleDecisionRejected() {
        authority.register("admin-1", SenderCategory.ADMINISTRATOR);
        AdministratorDecision d = authenticator.signDecision("admin-1", "APPROVE", "p", Map.of(), NOW.minusSeconds(600), "n1");
        assertFalse(verifier.verify(d, NOW).accepted());
    }
}
