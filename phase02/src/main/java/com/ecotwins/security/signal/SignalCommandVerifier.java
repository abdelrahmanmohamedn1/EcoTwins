package com.ecotwins.security.signal;

import com.ecotwins.security.audit.AuditEvents;
import com.ecotwins.security.audit.AuditLogger;
import com.ecotwins.security.config.SecurityConfig;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
import com.ecotwins.security.decision.AdministratorDecision;
import com.ecotwins.security.decision.DecisionVerificationResult;
import com.ecotwins.security.decision.DecisionVerifier;
import com.ecotwins.security.domain.AuditRecord;
import com.ecotwins.security.domain.CredentialPurpose;
import com.ecotwins.security.domain.CredentialRecord;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.keys.KeyManager;
import com.ecotwins.security.registry.CredentialPolicy;
import com.ecotwins.security.registry.SenderRegistry;
import com.ecotwins.security.replay.ReplayGuard;

import java.security.PublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Verifies {@link SignalCommand}s without mutating any Signal (FR-026, FR-027, FR-028, FR-029).
 *
 * <ul>
 *   <li>command signature verified with the registered Signal Controller key;</li>
 *   <li>Signal Controller must be ACTIVE + category SIGNAL_CONTROLLER with valid signing credential;</li>
 *   <li>linked Administrator decision ({@code authorizingDecisionId}) must be verified via {@link DecisionVerifier};</li>
 *   <li>freshness + replay checked; fails closed; returns boolean; no state mutation.</li>
 * </ul>
 */
public final class SignalCommandVerifier {

    private final SenderRegistry registry;
    private final KeyManager keyManager;
    private final AuditLogger auditLogger;
    private final SigningService signingService;
    private final DecisionVerifier decisionVerifier;
    private final ReplayGuard replayGuard;
    private final Duration freshnessWindow;
    private final String controllerId;
    private final SecureRandomProvider random;
    private final Clock clock;

    public SignalCommandVerifier(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger,
                                 SigningService signingService, DecisionVerifier decisionVerifier,
                                 ReplayGuard replayGuard, SecurityConfig config, String controllerId) {
        this(registry, keyManager, auditLogger, signingService, decisionVerifier, replayGuard,
                config.freshnessWindow(), controllerId, new SecureRandomProvider(), Clock.systemUTC());
    }

    public SignalCommandVerifier(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger,
                                 SigningService signingService, DecisionVerifier decisionVerifier,
                                 ReplayGuard replayGuard, Duration freshnessWindow, String controllerId,
                                 SecureRandomProvider random, Clock clock) {
        this.registry = registry;
        this.keyManager = keyManager;
        this.auditLogger = auditLogger;
        this.signingService = signingService;
        this.decisionVerifier = decisionVerifier;
        this.replayGuard = replayGuard;
        this.freshnessWindow = freshnessWindow;
        this.controllerId = controllerId;
        this.random = random;
        this.clock = clock;
    }

    /** Verify as of now. */
    public boolean verify(SignalCommand command) {
        return verify(command, clock.instant());
    }

    /** Verify as of {@code now}; returns boolean; never mutates a Signal; fails closed. */
    public boolean verify(SignalCommand command, Instant now) {
        try {
            boolean ok = verifyInternal(command, now, null);
            audit(ok ? AuditEvents.SIGNAL_COMMAND_ACCEPTED : AuditEvents.SIGNAL_COMMAND_REJECTED, command, ok);
            return ok;
        } catch (RuntimeException e) {
            audit(AuditEvents.SIGNAL_COMMAND_REJECTED, command, false);
            return false;
        }
    }

    /** Verify, additionally checking a supplied authorizing decision object (signature + active admin) without admin replay. */
    public boolean verify(SignalCommand command, AdministratorDecision authorizingDecision) {
        return verify(command, authorizingDecision, clock.instant());
    }

    public boolean verify(SignalCommand command, AdministratorDecision authorizingDecision, Instant now) {
        try {
            boolean ok = verifyInternal(command, now, authorizingDecision);
            audit(ok ? AuditEvents.SIGNAL_COMMAND_ACCEPTED : AuditEvents.SIGNAL_COMMAND_REJECTED, command, ok);
            return ok;
        } catch (RuntimeException e) {
            audit(AuditEvents.SIGNAL_COMMAND_REJECTED, command, false);
            return false;
        }
    }

    private boolean verifyInternal(SignalCommand command, Instant now, AdministratorDecision suppliedDecision) {
        if (command == null || now == null) {
            return false;
        }
        if (command.timestamp() == null || command.nonce() == null || command.nonce().isBlank()) {
            return false;
        }

        // 1. Signal Controller authentication
        Optional<RegisteredSender> controller = registry.findBySenderId(controllerId);
        if (controller.isEmpty() || controller.get().category() != SenderCategory.SIGNAL_CONTROLLER
                || controller.get().status() != SenderStatus.ACTIVE) {
            return false;
        }
        RegisteredSender c = controller.get();
        byte[] canonical = SignalCommandCanonical.unsignedBytes(command);
        boolean controllerSigOk = false;
        for (CredentialRecord cred : controllerSigningCredentials(c)) {
            if (!CredentialPolicy.isAccepted(CredentialPolicy.checkCredential(
                    Optional.of(cred), CredentialPurpose.SIGNING, command.timestamp(), now, freshnessWindow))) {
                continue;
            }
            PublicKey controllerKey = keyManager.findPublicKey(cred.keyId()).orElse(null);
            if (controllerKey != null && signingService.verify(controllerKey, canonical, command.signature())) {
                controllerSigOk = true;
                break;
            }
        }
        if (!controllerSigOk) {
            return false;
        }

        // 2. linked Administrator decision
        if (command.authorizingDecisionId() == null || command.authorizingDecisionId().isBlank()) {
            return false;
        }
        boolean decisionOk;
        if (suppliedDecision != null) {
            decisionOk = suppliedDecision.decisionId().equals(command.authorizingDecisionId())
                    && verifySuppliedDecision(suppliedDecision, now);
        } else {
            Optional<AdministratorDecision> verified = decisionVerifier.findVerifiedDecision(command.authorizingDecisionId());
            // re-verify the linked decision's signature + current admin authority WITHOUT consuming admin replay again
            decisionOk = verified.isPresent() && decisionVerifier.verifyWithoutReplay(verified.get(), now).accepted();
        }
        if (!decisionOk) {
            return false;
        }

        // 3. freshness + replay for the command itself (after signature verification)
        replayGuard.checkAndRecord(controllerId, command.nonce(), command.timestamp(), now);
        return true;
    }

    private boolean verifySuppliedDecision(AdministratorDecision decision, Instant now) {
        // verify signature + active admin + credential WITHOUT consuming admin replay again
        DecisionVerificationResult result = decisionVerifier.verifyWithoutReplay(decision, now);
        return result.accepted();
    }

    private java.util.List<CredentialRecord> controllerSigningCredentials(RegisteredSender c) {
        java.util.List<CredentialRecord> out = new java.util.ArrayList<>();
        for (CredentialRecord cred : registry.credentialsFor(c.senderId())) {
            if (cred.purpose() == CredentialPurpose.SIGNING) {
                out.add(cred);
            }
        }
        if (out.stream().noneMatch(cred -> cred.keyId().equals(c.signingKeyId()))) {
            registry.findCredential(c.signingKeyId())
                    .filter(cred -> cred.purpose() == CredentialPurpose.SIGNING)
                    .ifPresent(out::add);
        }
        return out;
    }

    private void audit(String eventType, SignalCommand command, boolean ok) {
        try {
            auditLogger.record(new AuditRecord(random.randomId(), clock.instant(), eventType,
                    controllerId, command == null ? null : command.signalId(),
                    ok ? AuditEvents.OUTCOME_ACCEPTED : AuditEvents.OUTCOME_REJECTED,
                    Map.of("commandType", command == null ? "" : command.commandType())));
        } catch (RuntimeException ignored) {
            // already fail-closed
        }
    }
}
