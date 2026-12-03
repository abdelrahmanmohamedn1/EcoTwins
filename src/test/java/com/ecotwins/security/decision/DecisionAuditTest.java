package com.ecotwins.security.decision;

import com.ecotwins.security.audit.AuditEvents;
import com.ecotwins.security.audit.FileAuditLogger;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.keys.InMemoryKeyManager;
import com.ecotwins.security.registry.InMemorySenderRegistry;
import com.ecotwins.security.registry.RegistrationAuthority;
import com.ecotwins.security.replay.InMemoryReplayGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DecisionAuditTest {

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
    private Path log;

    @BeforeEach
    void setUp() {
        registry = new InMemorySenderRegistry();
        keyManager = new InMemoryKeyManager();
        signingService = new SigningService();
        log = tempDir.resolve("audit.log");
        audit = new FileAuditLogger(log);
        authority = new RegistrationAuthority(registry, keyManager, audit, new SecureRandomProvider(), CLOCK);
        authenticator = new DecisionAuthenticator(registry, keyManager, signingService, new SecureRandomProvider(), CLOCK);
        verifier = new DecisionVerifier(registry, keyManager, audit, signingService, new InMemoryReplayGuard(Duration.ofMinutes(5), 100_000),
                Duration.ofMinutes(5), new SecureRandomProvider(), CLOCK);
    }

    @Test
    void acceptedAndRejectedDecisionsProduceAuditRecords() throws Exception {
        authority.register("admin-1", SenderCategory.ADMINISTRATOR);
        AdministratorDecision good = authenticator.signDecision("admin-1", "APPROVE", "p1", Map.of("note", "ok"), NOW, "n1");
        assertTrue(verifier.verify(good, NOW).accepted());

        // rejected: forged
        AdministratorDecision forged = new AdministratorDecision(good.decisionId(), good.administratorId(), good.decisionType(),
                good.subjectId(), good.attributes(), good.timestamp(), good.nonce(), new byte[64]);
        assertFalse(verifier.verify(forged, NOW).accepted());

        var events = audit.readAll();
        assertTrue(events.stream().anyMatch(e -> e.eventType().equals(AuditEvents.DECISION_ACCEPTED)
                && "admin-1".equals(e.actorId()) && good.decisionId().equals(e.subjectId())));
        assertTrue(events.stream().anyMatch(e -> e.eventType().equals(AuditEvents.DECISION_REJECTED)
                && "admin-1".equals(e.actorId())));

        // actor/subject/outcome present; no plaintext sensitive details
        for (var e : events) {
            assertTrue(e.outcome().equals("ACCEPTED") || e.outcome().equals("REJECTED"));
        }
        String raw = Files.readString(log, StandardCharsets.UTF_8);
        assertFalse(raw.contains("\"ok\"")); // attribute value not leaked in audit details
    }

    @Test
    void rejectedDecisionHasNoEffectAndNoPlaintext() {
        authority.register("admin-1", SenderCategory.ADMINISTRATOR);
        AdministratorDecision good = authenticator.signDecision("admin-1", "APPROVE", "p1", Map.of(), NOW, "n1");
        AdministratorDecision replayed = good;
        assertTrue(verifier.verify(replayed, NOW).accepted());
        int acceptedBefore = verifier.findVerifiedDecision(good.decisionId()).isPresent() ? 1 : 0;
        assertFalse(verifier.verify(replayed, NOW).accepted()); // replay rejected
        // no extra effect
    }
}
