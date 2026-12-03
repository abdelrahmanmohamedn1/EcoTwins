package com.ecotwins.security.signal;

import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.decision.AdministratorDecision;
import com.ecotwins.security.decision.DecisionVerificationResult;
import com.ecotwins.security.decision.DecisionVerifier;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.keys.KeyManager;
import com.ecotwins.security.registry.SenderRegistry;

import java.security.PrivateKey;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * The single component that issues Signal Commands (FR-026, glossary "Signal Controller").
 * Verifies a signed Administrator decision BEFORE creating + signing a command with the
 * Signal Controller's registered key. Refuses (empty) when the decision is unverified.
 */
public final class SignalController {

    private final String controllerId;
    private final SenderRegistry registry;
    private final KeyManager keyManager;
    private final SigningService signingService;
    private final DecisionVerifier decisionVerifier;
    private final SecureRandomProvider random;
    private final Clock clock;

    public SignalController(String controllerId, SenderRegistry registry, KeyManager keyManager,
                            SigningService signingService, DecisionVerifier decisionVerifier) {
        this(controllerId, registry, keyManager, signingService, decisionVerifier,
                new SecureRandomProvider(), Clock.systemUTC());
    }

    public SignalController(String controllerId, SenderRegistry registry, KeyManager keyManager,
                            SigningService signingService, DecisionVerifier decisionVerifier,
                            SecureRandomProvider random, Clock clock) {
        this.controllerId = controllerId;
        this.registry = registry;
        this.keyManager = keyManager;
        this.signingService = signingService;
        this.decisionVerifier = decisionVerifier;
        this.random = random;
        this.clock = clock;
    }

    /**
     * Issue a signed Signal Command only after the authorizing Administrator decision verifies.
     *
     * @return Optional.of(command) when issued; Optional.empty when decision unverified or controller invalid
     */
    public Optional<SignalCommand> issueCommand(AdministratorDecision authorizingDecision,
                                                String signalId, String commandType, Map<String, String> parameters) {
        return issueCommand(authorizingDecision, signalId, commandType, parameters, clock.instant());
    }

    public Optional<SignalCommand> issueCommand(AdministratorDecision authorizingDecision,
                                                String signalId, String commandType, Map<String, String> parameters,
                                                Instant timestamp) {
        // 1. verify the signed Administrator decision BEFORE issuing anything
        DecisionVerificationResult decisionResult = decisionVerifier.verify(authorizingDecision);
        if (decisionResult == null || !decisionResult.accepted()) {
            return Optional.empty(); // refuse
        }

        // 2. controller must be a registered ACTIVE Signal Controller
        Optional<RegisteredSender> controller = registry.findBySenderId(controllerId);
        if (controller.isEmpty() || controller.get().category() != SenderCategory.SIGNAL_CONTROLLER
                || controller.get().status() != SenderStatus.ACTIVE) {
            return Optional.empty();
        }
        PrivateKey controllerKey = keyManager.findPrivateKey(controller.get().signingKeyId()).orElse(null);
        if (controllerKey == null) {
            return Optional.empty();
        }
        if (signalId == null || signalId.isBlank() || commandType == null || commandType.isBlank()) {
            return Optional.empty();
        }

        String commandId = random.randomId();
        String nonce = random.randomId();
        String authorizingDecisionId = authorizingDecision.decisionId();

        byte[] canonical = SignalCommandCanonical.unsignedBytes(commandId, signalId, commandType, parameters,
                authorizingDecisionId, timestamp, nonce);
        byte[] signature = signingService.sign(controllerKey, canonical);

        return Optional.of(new SignalCommand(commandId, signalId, commandType, parameters, authorizingDecisionId,
                timestamp, nonce, signature));
    }

    public String controllerId() {
        return controllerId;
    }
}
