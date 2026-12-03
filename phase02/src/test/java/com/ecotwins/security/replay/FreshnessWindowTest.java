package com.ecotwins.security.replay;

import com.ecotwins.security.error.ReplayException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FreshnessWindowTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:05:00Z");
    private final InMemoryReplayGuard guard = new InMemoryReplayGuard(Duration.ofMinutes(5), 1000);

    @Test
    void insideWindowAcceptance() {
        Instant ts = NOW.minusSeconds(60); // 1 min old
        assertDoesNotThrow(() -> guard.checkAndRecord("s", "n", ts, NOW));
    }

    @Test
    void tooOldRejected() {
        Instant ts = NOW.minus(Duration.ofMinutes(5)).minusMillis(1); // just outside
        assertThrows(ReplayException.class, () -> guard.checkAndRecord("s", "n", ts, NOW));
    }

    @Test
    void futureDatedRejected() {
        Instant ts = NOW.plusMillis(1);
        assertThrows(ReplayException.class, () -> guard.checkAndRecord("s", "n", ts, NOW));
        Instant ts2 = NOW.plusSeconds(60);
        assertThrows(ReplayException.class, () -> guard.checkAndRecord("s", "n2", ts2, NOW));
    }

    @Test
    void exactBoundaryBehavior() {
        // timestamp == now - window : accepted
        Instant boundaryOld = NOW.minus(Duration.ofMinutes(5));
        assertDoesNotThrow(() -> guard.checkAndRecord("s", "old", boundaryOld, NOW));
        // timestamp == now : accepted
        assertDoesNotThrow(() -> guard.checkAndRecord("s", "now", NOW, NOW));
    }

    @Test
    void missingNonceOrSenderRejected() {
        assertThrows(ReplayException.class, () -> guard.checkAndRecord("s", null, NOW, NOW));
        assertThrows(ReplayException.class, () -> guard.checkAndRecord("s", " ", NOW, NOW));
        assertThrows(ReplayException.class, () -> guard.checkAndRecord(null, "n", NOW, NOW));
    }
}
