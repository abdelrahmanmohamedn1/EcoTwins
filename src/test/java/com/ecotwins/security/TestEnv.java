package com.ecotwins.security;

import com.ecotwins.security.audit.AuditLogger;
import com.ecotwins.security.audit.FileAuditLogger;
import com.ecotwins.security.config.SecurityConfig;
import com.ecotwins.security.crypto.EncryptionService;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.keys.InMemoryKeyManager;
import com.ecotwins.security.keys.KeyManager;
import com.ecotwins.security.messaging.MessageProtector;
import com.ecotwins.security.messaging.MessageSigner;
import com.ecotwins.security.messaging.MessageVerifier;
import com.ecotwins.security.messaging.ProtectedMessage;
import com.ecotwins.security.messaging.SignedMessage;
import com.ecotwins.security.registry.InMemorySenderRegistry;
import com.ecotwins.security.registry.RegistrationAuthority;
import com.ecotwins.security.registry.SenderRegistry;
import com.ecotwins.security.replay.InMemoryReplayGuard;
import com.ecotwins.security.replay.ReplayGuard;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

/** Shared test wiring. Not a test itself. */
public final class TestEnv {

    public final SecurityConfig config;
    public final KeyManager keyManager = new InMemoryKeyManager();
    public final SenderRegistry registry = new InMemorySenderRegistry();
    public final AuditLogger audit;
    public final SigningService signingService = new SigningService();
    public final EncryptionService encryptionService = new EncryptionService();
    public final SecureRandomProvider random = new SecureRandomProvider();
    public final RegistrationAuthority authority;
    public final MessageSigner messageSigner;
    public final MessageProtector messageProtector;
    public final ReplayGuard replayGuard;
    public final MessageVerifier messageVerifier;
    public final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    public TestEnv(Path tmp) {
        this(tmp, SecurityConfig.defaults().withAuditLogPath(tmp.resolve("audit.log")));
    }

    public TestEnv(Path tmp, SecurityConfig config) {
        this.config = config;
        this.audit = new FileAuditLogger(config.auditLogPath());
        this.authority = new RegistrationAuthority(registry, keyManager, audit, random, clock);
        this.messageSigner = new MessageSigner(keyManager, signingService, random);
        this.messageProtector = new MessageProtector(registry, keyManager, signingService, encryptionService, random);
        this.replayGuard = new InMemoryReplayGuard(config.freshnessWindow(), config.replayCacheMaxEntries());
        this.messageVerifier = new MessageVerifier(registry, keyManager, audit, signingService, encryptionService,
                replayGuard, config.freshnessWindow(), random, clock);
    }

    public com.ecotwins.security.domain.RegisteredSender register(String senderId, SenderCategory category) {
        return authority.register(senderId, category);
    }

    public SignedMessage sign(String senderId, String recipientId, com.ecotwins.security.domain.MessageType type,
                              byte[] payload, Instant timestamp, String nonce) {
        var sender = registry.findBySenderId(senderId).orElseThrow();
        return messageSigner.sign(senderId, recipientId, type, payload, timestamp, nonce, sender.signingKeyId());
    }

    public ProtectedMessage protect(String senderId, String recipientId, com.ecotwins.security.domain.MessageType type,
                                    byte[] payload, Instant timestamp, String nonce) {
        return messageProtector.protect(senderId, recipientId, type, payload, timestamp, nonce);
    }

    public Duration freshness() {
        return config.freshnessWindow();
    }
}
