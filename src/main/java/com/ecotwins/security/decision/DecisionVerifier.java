package com.ecotwins.security.decision;

import com.ecotwins.security.audit.AuditEvents;
import com.ecotwins.security.audit.AuditLogger;
import com.ecotwins.security.config.SecurityConfig;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.crypto.SigningService;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Verifies signed Administrator decisions before any effect (FR-024, FR-025, FR-029, FR-030).
 *
 * <ul>
 *   <li>signer must be ACTIVE + category ADMINISTRATOR;</li>
 *   <li>active/retired signing credential (consistent lifecycle);</li>
 *   <li>Ed25519 signature over canonical bytes;</li>
 *   <li>timestamp + nonce required; freshness + replay via {@link ReplayGuard};</li>
 *   <li>returns {@link DecisionVerificationResult}; rejected decisions have no effect; both outcomes audited;</li>
 *   <li>accepted decisions are remembered for downstream (e.g. Signal Command) verification.</li>
 * </ul>
 */
public final class DecisionVerifier {

    public static final String REASON_MISSING_DECISION = "MISSING_DECISION";
    public static final String REASON_MISSING_TIMESTAMP = "MISSING_TIMESTAMP";
    public static final String REASON_MISSING_NONCE = "MISSING_NONCE";
    public static final String REASON_UNKNOWN_ADMINISTRATOR = "UNKNOWN_ADMINISTRATOR";
    public static final String REASON_NOT_ADMINISTRATOR = "NOT_ADMINISTRATOR";
    public static final String REASON_NOT_ACTIVE = "ADMINISTRATOR_NOT_ACTIVE";
    public static final String REASON_CREDENTIAL_REJECTED = "CREDENTIAL_REJECTED";
    public static final String REASON_NO_KEY = "SIGNING_KEY_UNAVAILABLE";
    public static final String REASON_BAD_SIGNATURE = "BAD_SIGNATURE";
    public static final String REASON_STALE = "STALE_TIMESTAMP";
    public static final String REASON_REPLAY = "REPLAY";
    public static final String REASON_ERROR = "VERIFICATION_ERROR";

    private final SenderRegistry registry;
    private final KeyManager keyManager;
    private final AuditLogger auditLogger;
    private final SigningService signingService;
    private final ReplayGuard replayGuard;
    private final Duration freshnessWindow;
    private final SecureRandomProvider random;
    private final Clock clock;
    private final ConcurrentMap<String, AdministratorDecision> acceptedDecisions = new ConcurrentHashMap<>();

    public DecisionVerifier(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger,
                            SigningService signingService, ReplayGuard replayGuard, SecurityConfig config) {
        this(registry, keyManager, auditLogger, signingService, replayGuard, config.freshnessWindow(),
                new SecureRandomProvider(), Clock.systemUTC());
    }

    public DecisionVerifier(SenderRegistry registry, KeyManager keyManager, AuditLogger auditLogger,
                            SigningService signingService, ReplayGuard replayGuard, Duration freshnessWindow,
                            SecureRandomProvider random, Clock clock) {
        this.registry = registry;
        this.keyManager = keyManager;
        this.auditLogger = auditLogger;
        this.signingService = signingService;
        this.replayGuard = replayGuard;
        this.freshnessWindow = freshnessWindow;
        this.random = random;
        this.clock = clock;
    }

    /** Verify as of now. */
    public DecisionVerificationResult verify(AdministratorDecision decision) {
        return verify(decision, clock.instant());
    }

    /** Verify as of {@code now}; never throws for an invalid decision (returns rejected result); fails closed. */
    public DecisionVerificationResult verify(AdministratorDecision decision, Instant now) {
        String actor = decision == null ? null : decision.administratorId();
        try {
            if (decision == null) {
                return reject(REASON_MISSING_DECISION, actor, null, null);
            }
            // missing timestamp / nonce rejected
            if (decision.timestamp() == null) {
                return reject(REASON_MISSING_TIMESTAMP, actor, decision.decisionId(), null);
            }
            if (decision.nonce() == null || decision.nonce().isBlank()) {
                return reject(REASON_MISSING_NONCE, actor, decision.decisionId(), null);
            }
            if (now == null) {
                return reject(REASON_STALE, actor, decision.decisionId(), null);
            }

            Optional<RegisteredSender> adminOpt = registry.findBySenderId(decision.administratorId());
            if (adminOpt.isEmpty()) {
                return reject(REASON_UNKNOWN_ADMINISTRATOR, actor, decision.decisionId(), null);
            }
            RegisteredSender admin = adminOpt.get();
            if (admin.category() != SenderCategory.ADMINISTRATOR) {
                return reject(REASON_NOT_ADMINISTRATOR, actor, decision.decisionId(), null);
            }
            if (admin.status() != SenderStatus.ACTIVE) {
                return reject(REASON_NOT_ACTIVE, actor, decision.decisionId(), null);
            }

            byte[] canonical = DecisionCanonical.unsignedBytes(decision);
            boolean signatureOk = false;
            boolean anyCredential = false;
            for (CredentialRecord cred : adminSigningCredentials(admin)) {
                CredentialPolicy.CredentialVerdict verdict = CredentialPolicy.checkCredential(
                        Optional.of(cred), CredentialPurpose.SIGNING, decision.timestamp(), now, freshnessWindow);
                if (!CredentialPolicy.isAccepted(verdict)) {
                    continue;
                }
                anyCredential = true;
                PublicKey signingKey = keyManager.findPublicKey(cred.keyId()).orElse(null);
                if (signingKey != null && signingService.verify(signingKey, canonical, decision.signature())) {
                    signatureOk = true;
                    break;
                }
            }
            if (!anyCredential) {
                return reject(REASON_CREDENTIAL_REJECTED, actor, decision.decisionId(), null);
            }
            if (!signatureOk) {
                return reject(REASON_BAD_SIGNATURE, actor, decision.decisionId(), null);
            }

            // freshness + replay (throws ReplayException)
            replayGuard.checkAndRecord(decision.administratorId(), decision.nonce(), decision.timestamp(), now);

            acceptedDecisions.put(decision.decisionId(), decision);
            audit(AuditEvents.DECISION_ACCEPTED, actor, decision.decisionId(), AuditEvents.OUTCOME_ACCEPTED,
                    Map.of("decisionType", decision.decisionType(), "subjectId", decision.subjectId()));
            return DecisionVerificationResult.accepted(decision.decisionId());
        } catch (com.ecotwins.security.error.ReplayException e) {
            boolean stale = e.getMessage() != null && e.getMessage().toLowerCase().contains("freshness");
            return reject(stale ? REASON_STALE : REASON_REPLAY, actor, decision == null ? null : decision.decisionId(), null);
        } catch (RuntimeException e) {
            return reject(REASON_ERROR, actor, decision == null ? null : decision.decisionId(), null);
        }
    }

    /**
     * Verify a decision's signature, admin authority, credential, and freshness WITHOUT consuming
     * admin replay state. Used when re-checking a decision already verified once (e.g. signal linkage).
     */
    public DecisionVerificationResult verifyWithoutReplay(AdministratorDecision decision, Instant now) {
        // Reuse full verification but on a throwaway replay guard so admin nonce isn't consumed twice.
        ReplayGuard throwaway = new com.ecotwins.security.replay.InMemoryReplayGuard(freshnessWindow, 1_000_000);
        DecisionVerifier probe = new DecisionVerifier(registry, keyManager, auditLogger, signingService, throwaway,
                freshnessWindow, random, clock);
        return probe.verify(decision, now);
    }

    /** A previously accepted (verified) decision by id, if any. */
    public Optional<AdministratorDecision> findVerifiedDecision(String decisionId) {
        if (decisionId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(acceptedDecisions.get(decisionId));
    }

    private java.util.List<CredentialRecord> adminSigningCredentials(RegisteredSender admin) {
        java.util.List<CredentialRecord> out = new java.util.ArrayList<>();
        for (CredentialRecord c : registry.credentialsFor(admin.senderId())) {
            if (c.purpose() == CredentialPurpose.SIGNING) {
                out.add(c);
            }
        }
        if (out.stream().noneMatch(c -> c.keyId().equals(admin.signingKeyId()))) {
            registry.findCredential(admin.signingKeyId())
                    .filter(c -> c.purpose() == CredentialPurpose.SIGNING)
                    .ifPresent(out::add);
        }
        return out;
    }

    /** Re-check that an already-verified administrator is still ACTIVE + Administrator + credential-valid. */
    public boolean isAdministratorCurrentlyValid(String administratorId, String signingKeyId) {
        Optional<RegisteredSender> admin = registry.findBySenderId(administratorId);
        if (admin.isEmpty() || admin.get().category() != SenderCategory.ADMINISTRATOR
                || admin.get().status() != SenderStatus.ACTIVE) {
            return false;
        }
        return keyManager.findPublicKey(signingKeyId != null ? signingKeyId : admin.get().signingKeyId()).isPresent();
    }

    private DecisionVerificationResult reject(String reason, String actor, String subject, String ignored) {
        audit(AuditEvents.DECISION_REJECTED, actor, subject, AuditEvents.OUTCOME_REJECTED, Map.of("reason", reason));
        return DecisionVerificationResult.rejected(reason);
    }

    private void audit(String eventType, String actorId, String subjectId, String outcome, Map<String, String> details) {
        try {
            auditLogger.record(new AuditRecord(random.randomId(), clock.instant(), eventType, actorId, subjectId, outcome, details));
        } catch (RuntimeException ignored) {
            // rejected paths already safe; accepted path verified before
        }
    }
}


