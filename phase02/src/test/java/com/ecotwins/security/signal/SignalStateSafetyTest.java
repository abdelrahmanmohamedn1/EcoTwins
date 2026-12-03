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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignalStateSafetyTest {

    @TempDir
    Path tempDir;

    private TestEnv env;
    private Instant now;
    private DecisionVerifier decisionVerifier;
    private SignalController controller;
    private SignalCommandVerifier commandVerifier;
    private DecisionAuthenticator decisionAuthenticator;
    private InMemoryReplayGuard replay;
    private SimulatedSignal signal;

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
        signal = new SimulatedSignal("signal-1", "BASELINE", commandVerifier);
    }

    @Test
    void signalStateUnchangedOnEveryRejectedCommand() {
        SignalState before = signal.getState();
        // null
        assertFalse(signal.apply(null));
        assertEquals(before, signal.getState());
        // command for different signal
        AdministratorDecision d = decisionAuthenticator.signDecision("admin", "APPROVE", "other", Map.of(), now, "d1");
        var cmdOpt = controller.issueCommand(d, "other-signal", "SET_GREEN", Map.of(), now);
        if (cmdOpt.isPresent()) {
            assertFalse(signal.apply(cmdOpt.get()));
            assertEquals(before, signal.getState());
        }
        // forged command (bad signature)
        AdministratorDecision d2 = decisionAuthenticator.signDecision("admin", "APPROVE", "signal-1", Map.of(), now, "d2");
        var cmd = controller.issueCommand(d2, "signal-1", "SET_GREEN", Map.of(), now).orElseThrow();
        byte[] sig = cmd.signature(); sig[0] ^= 1;
        SignalCommand forged = new SignalCommand(cmd.commandId(), cmd.signalId(), cmd.commandType(), cmd.parameters(),
                cmd.authorizingDecisionId(), cmd.timestamp(), cmd.nonce(), sig);
        assertFalse(signal.apply(forged));
        assertEquals(before, signal.getState());
        assertEquals("BASELINE", signal.getState().mode());
        assertEquals(0, signal.getState().version());
    }

    @Test
    void validCommandAppliesAndRepeatedValidFollowsReplayPolicy() {
        AdministratorDecision d = decisionAuthenticator.signDecision("admin", "APPROVE", "signal-1", Map.of(), now, "d1");
        SignalCommand cmd = controller.issueCommand(d, "signal-1", "SET_GREEN", Map.of(), now).orElseThrow();
        SignalState before = signal.getState();
        assertTrue(signal.apply(cmd));
        assertEquals(before.version() + 1, signal.getState().version());
        assertEquals("SET_GREEN", signal.getState().mode());
        // repeated valid command handling follows replay policy => replayed rejected, state unchanged
        SignalState afterFirst = signal.getState();
        assertFalse(signal.apply(cmd));
        assertEquals(afterFirst, signal.getState());
    }

    @Test
    void signalExposesPriorStateAfterFailure() {
        SignalState prior = signal.getState();
        assertFalse(signal.apply(new SignalCommand("c", "signal-1", "SET_RED", Map.of(), "nope", now, "n", new byte[64])));
        assertEquals(prior, signal.getState());
    }
}
