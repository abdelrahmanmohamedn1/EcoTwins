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

class SignalControllerDecisionGateTest {

    @TempDir
    Path tempDir;

    private TestEnv env;
    private Instant now;
    private DecisionVerifier decisionVerifier;
    private SignalController controller;
    private SignalCommandVerifier commandVerifier;
    private DecisionAuthenticator decisionAuthenticator;
    private InMemoryReplayGuard replay;

    @BeforeEach
    void setUp() {
        env = new TestEnv(tempDir);
        now = env.clock.instant();
        env.register("controller", SenderCategory.SIGNAL_CONTROLLER);
        env.register("admin", SenderCategory.ADMINISTRATOR);
        replay = new InMemoryReplayGuard(Duration.ofMinutes(5), 100_000);
        decisionVerifier = new DecisionVerifier(env.registry, env.keyManager, env.audit, env.signingService, replay,
                Duration.ofMinutes(5), new SecureRandomProvider(), env.clock);
        controller = new SignalController("controller", env.registry, env.keyManager, env.signingService, decisionVerifier);
        commandVerifier = new SignalCommandVerifier(env.registry, env.keyManager, env.audit, env.signingService,
                decisionVerifier, replay, Duration.ofMinutes(5), "controller", new SecureRandomProvider(), env.clock);
        decisionAuthenticator = new DecisionAuthenticator(env.registry, env.keyManager, env.signingService, new SecureRandomProvider(), env.clock);
    }

    @Test
    void refusesWhenDecisionUnverified() {
        AdministratorDecision d = decisionAuthenticator.signDecision("admin", "APPROVE", "signal-1", Map.of(), now, "d1");
        // tamper signature => unverified
        AdministratorDecision tampered = new AdministratorDecision(d.decisionId(), d.administratorId(), d.decisionType(),
                d.subjectId(), d.attributes(), d.timestamp(), d.nonce(), new byte[64]);
        Optional<SignalCommand> cmd = controller.issueCommand(tampered, "signal-1", "SET_GREEN", Map.of(), now);
        assertFalse(cmd.isPresent());

        // null decision
        assertFalse(controller.issueCommand(null, "signal-1", "SET_GREEN", Map.of(), now).isPresent());
    }

    @Test
    void issuesVerifiableCommandOnlyWhenDecisionVerifies() {
        AdministratorDecision d = decisionAuthenticator.signDecision("admin", "APPROVE", "signal-1", Map.of(), now, "d1");
        Optional<SignalCommand> cmd = controller.issueCommand(d, "signal-1", "SET_GREEN", Map.of(), now);
        assertTrue(cmd.isPresent());
        assertTrue(commandVerifier.verify(cmd.get(), now));
    }
}
