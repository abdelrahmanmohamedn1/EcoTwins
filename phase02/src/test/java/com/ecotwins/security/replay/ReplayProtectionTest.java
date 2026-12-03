package com.ecotwins.security.replay;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.error.ReplayException;
import com.ecotwins.security.messaging.ProtectedMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReplayProtectionTest {

    @TempDir
    Path tempDir;

    @Test
    void firstAcceptanceThenReplayRejected() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        ProtectedMessage pm = env.protect("sender", "recipient", MessageType.EMERGENCY_REPORT,
                "x".getBytes(StandardCharsets.UTF_8), env.clock.instant(), "nonce-1");
        // first acceptance
        byte[] out = env.messageVerifier.verify(pm, env.clock.instant());
        assertArrayEquals("x".getBytes(StandardCharsets.UTF_8), out);
        // identical replay rejection
        assertThrows(ReplayException.class, () -> env.messageVerifier.verify(pm, env.clock.instant()));
    }

    @Test
    void sameNonceDifferentContentRejected() {
        InMemoryReplayGuard guard = new InMemoryReplayGuard(java.time.Duration.ofMinutes(5), 1000);
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        guard.checkAndRecord("sender", "n1", now, now); // first
        // same nonce reused with different content (content isn't a guard input, but nonce reuse is rejected regardless)
        assertThrows(ReplayException.class, () -> guard.checkAndRecord("sender", "n1", now, now));
    }

    @Test
    void distinctFreshMessagesAccepted() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        ProtectedMessage a = env.protect("sender", "recipient", MessageType.SENSOR_READING, "a".getBytes(StandardCharsets.UTF_8), env.clock.instant(), "n1");
        ProtectedMessage b = env.protect("sender", "recipient", MessageType.SENSOR_READING, "b".getBytes(StandardCharsets.UTF_8), env.clock.instant(), "n2");
        assertDoesNotThrow(() -> env.messageVerifier.verify(a, env.clock.instant()));
        assertDoesNotThrow(() -> env.messageVerifier.verify(b, env.clock.instant()));
    }

    @Test
    void distinctSendersSameNonceBothAccepted() {
        InMemoryReplayGuard guard = new InMemoryReplayGuard(java.time.Duration.ofMinutes(5), 1000);
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        guard.checkAndRecord("s1", "n1", now, now);
        assertDoesNotThrow(() -> guard.checkAndRecord("s2", "n1", now, now));
    }
}
