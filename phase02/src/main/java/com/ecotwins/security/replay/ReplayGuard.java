package com.ecotwins.security.replay;

import com.ecotwins.security.error.ReplayException;

import java.time.Instant;

/** Replay + freshness protection (FR-018, FR-019, FR-020, FR-021, FR-022). */
public interface ReplayGuard {

    /**
     * Verify {@code timestamp} is within the freshness window as of {@code now} and not future-dated,
     * and that {@code (senderId, nonce)} has not been seen before; then record it atomically.
     *
     * @throws ReplayException if stale, future-dated, replayed, or capacity exceeded (fail closed)
     */
    void checkAndRecord(String senderId, String nonce, Instant timestamp, Instant now);
}
