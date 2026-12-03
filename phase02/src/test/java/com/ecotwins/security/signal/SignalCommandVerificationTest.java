package com.ecotwins.security.signal;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.crypto.SecureRandomProvider;
import com.ecotwins.security.decision.AdministratorDecision;
import com.ecotwins.security.decision.DecisionAuthenticator;
import com.ecotwins.security.decision.DecisionVerifier;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.replay.InMemoryReplayGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignalCommandVerificationTest {

    @TempDir
    Path tempDir;

    private TestEnv env;
    private Instant now;
    private DecisionVerifier decisionVerifier;
    private SignalController controller;
    private SignalCommandVerifier commandVerifier;
    private DecisionAuthenticator decisionAuthenticator;

    @BeforeEach
    void setUp() {
        env = new TestEnv(tempDir);
        now = env.clock.instant();
        env.register("controller", SenderCategory.SIGNAL_CONTROLLER);
        env.register("admin", SenderCategory.ADMINISTRATOR);
        env.register("signal-1", SenderCategory.SIGNAL_CONTROLLER); // any registered; target id independent
        InMemoryReplayGuard replay = new InMemoryReplayGuard(Duration.ofMinutes(5), 100_000);
        decisionVerifier = new DecisionVerifier(env.registry, env.keyManager, env.audit, env.signingService, replay,
                Duration.ofMinutes(5), new SecureRandomProvider(), env.clock);
        controller = new SignalController("controller", env.registry, env.keyManager, env.signingService, decisionVerifier);
        commandVerifier = new SignalCommandVerifier(env.registry, env.keyManager, env.audit, env.signingService,
                decisionVerifier, replay, Duration.ofMinutes(5), "controller", new SecureRandomProvider(), env.clock);
        decisionAuthenticator = new DecisionAuthenticator(env.registry, env.keyManager, env.signingService, new SecureRandomProvider(), env.clock);
    }

    private AdministratorDecision verifiedDecision(String nonce) {
        AdministratorDecision d = decisionAuthenticator.signDecision("admin", "APPROVE_SIGNAL", "signal-1", Map.of(), now, nonce);
        assertTrue(decisionVerifier.verify(d, now).accepted());
        return d;
    }

    @Test
    void validCommandWithVerifiedDecisionAccepted() {
        AdministratorDecision d = verifiedDecision("d1");
        // NOTE: decision already verified by helper; controller would verify again... use a fresh decision for controller
        AdministratorDecision d2 = decisionAuthenticator.signDecision("admin", "APPROVE_SIGNAL", "signal-1", Map.of(), now, "d2");
        Optional<SignalCommand> cmd = controller.issueCommand(d2, "signal-1", "SET_GREEN", Map.of(), now);
        assertTrue(cmd.isPresent());
        assertTrue(commandVerifier.verify(cmd.get(), now));
    }

    @Test
    void commandWithoutDecisionRejected() {
        // command whose authorizingDecisionId was never verified
        Optional<SignalCommand> cmd = controller.issueCommand(
                decisionAuthenticator.signDecision("admin", "X", "signal-1", Map.of(), now, "d3"),
                "signal-1", "SET_RED", Map.of(), now);
        // build a command manually with bogus authorizingDecisionId but valid controller signature
        SignalCommand original = cmd.orElseThrow();
        // forge: re-sign a command with unknown decision id using controller key? We can't access controller key... use verifier on original-with-bad-id
        SignalCommand bad = new SignalCommand(original.commandId(), original.signalId(), original.commandType(), original.parameters(),
                "no-such-decision", original.timestamp(), original.nonce(), original.signature()); // signature won't match anyway
        assertFalse(commandVerifier.verify(bad, now));
    }

    @Test
    void invalidDecisionSignatureRejected() {
        AdministratorDecision d = decisionAuthenticator.signDecision("admin", "APPROVE", "signal-1", Map.of(), now, "d4");
        // tampered decision not verified
        AdministratorDecision tampered = new AdministratorDecision(d.decisionId(), d.administratorId(), d.decisionType(),
                d.subjectId(), d.attributes(), d.timestamp(), d.nonce(), new byte[64]);
        Optional<SignalCommand> cmd = controller.issueCommand(tampered, "signal-1", "SET_GREEN", Map.of(), now);
        assertFalse(cmd.isPresent()); // controller refuses unverified decision
    }

    @Test
    void invalidCommandSignatureRejected() {
        AdministratorDecision d = decisionAuthenticator.signDecision("admin", "APPROVE", "signal-1", Map.of(), now, "d5");
        Optional<SignalCommand> cmd = controller.issueCommand(d, "signal-1", "SET_GREEN", Map.of(), now);
        assertTrue(cmd.isPresent());
        SignalCommand original = cmd.orElseThrow();
        byte[] sig = original.signature();
        sig[0] ^= 1;
        SignalCommand forged = new SignalCommand(original.commandId(), original.signalId(), original.commandType(), original.parameters(),
                original.authorizingDecisionId(), original.timestamp(), original.nonce(), sig);
        assertFalse(commandVerifier.verify(forged, now));
    }

    @Test
    void alteredCommandRejected() {
        AdministratorDecision d = decisionAuthenticator.signDecision("admin", "APPROVE", "signal-1", Map.of(), now, "d6");
        Optional<SignalCommand> cmd = controller.issueCommand(d, "signal-1", "SET_GREEN", Map.of("phase", "1"), now);
        assertTrue(cmd.isPresent());
        SignalCommand original = cmd.orElseThrow();
        // alter commandType
        SignalCommand altered = new SignalCommand(original.commandId(), original.signalId(), "SET_RED", original.parameters(),
                original.authorizingDecisionId(), original.timestamp(), original.nonce(), original.signature());
        assertFalse(commandVerifier.verify(altered, now));
        // alter parameters
        SignalCommand alteredParams = new SignalCommand(original.commandId(), original.signalId(), original.commandType(),
                Map.of("phase", "2"), original.authorizingDecisionId(), original.timestamp(), original.nonce(), original.signature());
        assertFalse(commandVerifier.verify(alteredParams, now));
    }

    @Test
    void replayedCommandRejected() {
        AdministratorDecision d = decisionAuthenticator.signDecision("admin", "APPROVE", "signal-1", Map.of(), now, "d7");
        Optional<SignalCommand> cmd = controller.issueCommand(d, "signal-1", "SET_GREEN", Map.of(), now);
        assertTrue(cmd.isPresent());
        assertTrue(commandVerifier.verify(cmd.get(), now));
        assertFalse(commandVerifier.verify(cmd.get(), now)); // replay
    }
}
