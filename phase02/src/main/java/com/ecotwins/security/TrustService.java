package com.ecotwins.security;

import com.ecotwins.security.audit.AuditLogger;
import com.ecotwins.security.audit.FileAuditLogger;
import com.ecotwins.security.config.SecurityConfig;
import com.ecotwins.security.crypto.EncryptionService;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.decision.AdministratorDecision;
import com.ecotwins.security.decision.DecisionAuthenticator;
import com.ecotwins.security.decision.DecisionVerificationResult;
import com.ecotwins.security.decision.DecisionVerifier;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.keys.FileKeyStoreKeyManager;
import com.ecotwins.security.keys.InMemoryKeyManager;
import com.ecotwins.security.keys.KeyManager;
import com.ecotwins.security.messaging.MessageProtector;
import com.ecotwins.security.messaging.MessageVerifier;
import com.ecotwins.security.messaging.ProtectedMessage;
import com.ecotwins.security.registry.InMemorySenderRegistry;
import com.ecotwins.security.registry.RegistrationAuthority;
import com.ecotwins.security.registry.SenderRegistry;
import com.ecotwins.security.replay.InMemoryReplayGuard;
import com.ecotwins.security.replay.ReplayGuard;
import com.ecotwins.security.signal.SignalCommand;
import com.ecotwins.security.signal.SignalCommandVerifier;
import com.ecotwins.security.signal.SignalController;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Reusable facade wiring the whole trust layer (FR-031).
 *
 * <p>One constructor wires {@link SecurityConfig}, {@link KeyManager}, {@link SenderRegistry},
 * {@link RegistrationAuthority}, {@link SigningService}, {@link EncryptionService}, {@link ReplayGuard},
 * {@link AuditLogger}, {@link MessageProtector}, {@link MessageVerifier}, {@link DecisionAuthenticator},
 * {@link DecisionVerifier}, {@link SignalController}, and {@link SignalCommandVerifier}; public operations
 * expose registration, key lifecycle, protected messaging, decision authentication/verification, and
 * signal-command issuance/verification.
 */
public final class TrustService {

    private final SecurityConfig config;
    private final KeyManager keyManager;
    private final SenderRegistry registry;
    private final AuditLogger auditLogger;
    private final SigningService signingService;
    private final EncryptionService encryptionService;
    private final ReplayGuard replayGuard;
    private final SecureRandomProvider random;
    private final RegistrationAuthority registrationAuthority;
    private final MessageProtector messageProtector;
    private final MessageVerifier messageVerifier;
    private final DecisionAuthenticator decisionAuthenticator;
    private final DecisionVerifier decisionVerifier;
    private final SignalController signalController;
    private final SignalCommandVerifier signalCommandVerifier;

    public TrustService(SecurityConfig config, KeyManager keyManager, AuditLogger auditLogger, String signalControllerId) {
        this.config = config;
        this.keyManager = keyManager;
        this.registry = new InMemorySenderRegistry();
        this.auditLogger = auditLogger;
        this.signingService = new SigningService();
        this.encryptionService = new EncryptionService();
        this.random = new SecureRandomProvider();
        this.replayGuard = new InMemoryReplayGuard(config.freshnessWindow(), config.replayCacheMaxEntries());
        this.registrationAuthority = new RegistrationAuthority(registry, keyManager, auditLogger, random, java.time.Clock.systemUTC());
        this.messageProtector = new MessageProtector(registry, keyManager, signingService, encryptionService, random);
        this.messageVerifier = new MessageVerifier(registry, keyManager, auditLogger, signingService, encryptionService,
                replayGuard, config);
        this.decisionAuthenticator = new DecisionAuthenticator(registry, keyManager, signingService, random, java.time.Clock.systemUTC());
        this.decisionVerifier = new DecisionVerifier(registry, keyManager, auditLogger, signingService, replayGuard, config);
        this.signalController = new SignalController(signalControllerId, registry, keyManager, signingService, decisionVerifier);
        this.signalCommandVerifier = new SignalCommandVerifier(registry, keyManager, auditLogger, signingService,
                decisionVerifier, replayGuard, config, signalControllerId);
    }

    /** Build with in-memory key manager + file audit logger. */
    public static TrustService withInMemoryKeys(SecurityConfig config, String signalControllerId) {
        return new TrustService(config, new InMemoryKeyManager(), new FileAuditLogger(config.auditLogPath()), signalControllerId);
    }

    /** Build with PKCS12 file keystore (password from env) + file audit logger. */
    public static TrustService open(SecurityConfig config, String signalControllerId) {
        return new TrustService(config, FileKeyStoreKeyManager.open(config),
                new FileAuditLogger(config.auditLogPath()), signalControllerId);
    }

    // ---- registration & lifecycle ----

    public RegisteredSender register(String senderId, SenderCategory category) {
        return registrationAuthority.register(senderId, category);
    }

    public void rotateKeys(String senderId) {
        registrationAuthority.rotateKeys(senderId);
    }

    public void suspendSender(String senderId) {
        registrationAuthority.suspendSender(senderId);
    }

    public void reactivateSender(String senderId) {
        registrationAuthority.reactivateSender(senderId);
    }

    public void revokeSender(String senderId) {
        registrationAuthority.revokeSender(senderId);
    }

    public void revokeCredential(String keyId) {
        registrationAuthority.revokeCredential(keyId);
    }

    // ---- protected messaging ----

    public ProtectedMessage protect(String senderId, String recipientId, MessageType type, byte[] payload) {
        return messageProtector.protect(senderId, recipientId, type, payload);
    }

    public byte[] verify(ProtectedMessage message) {
        return messageVerifier.verify(message);
    }

    // ---- administrator decisions ----

    public AdministratorDecision signDecision(String administratorId, String decisionType, String subjectId,
                                              Map<String, String> attributes) {
        return decisionAuthenticator.signDecision(administratorId, decisionType, subjectId, attributes);
    }

    public DecisionVerificationResult verifyDecision(AdministratorDecision decision) {
        return decisionVerifier.verify(decision);
    }

    // ---- signal commands ----

    public Optional<SignalCommand> issueSignalCommand(AdministratorDecision authorizingDecision, String signalId,
                                                      String commandType, Map<String, String> parameters) {
        return signalController.issueCommand(authorizingDecision, signalId, commandType, parameters);
    }

    public boolean verifySignalCommand(SignalCommand command) {
        return signalCommandVerifier.verify(command);
    }

    // ---- accessors ----

    public SecurityConfig config() { return config; }
    public KeyManager keyManager() { return keyManager; }
    public SenderRegistry registry() { return registry; }
    public RegistrationAuthority registrationAuthority() { return registrationAuthority; }
    public AuditLogger auditLogger() { return auditLogger; }
    public SigningService signingService() { return signingService; }
    public EncryptionService encryptionService() { return encryptionService; }
    public ReplayGuard replayGuard() { return replayGuard; }
    public MessageProtector messageProtector() { return messageProtector; }
    public MessageVerifier messageVerifier() { return messageVerifier; }
    public DecisionAuthenticator decisionAuthenticator() { return decisionAuthenticator; }
    public DecisionVerifier decisionVerifier() { return decisionVerifier; }
    public SignalController signalController() { return signalController; }
    public SignalCommandVerifier signalCommandVerifier() { return signalCommandVerifier; }

    /** Convenience for tests. */
    public Instant now() { return Instant.now(); }
}
