package com.ecotwins.security.replay;

import com.ecotwins.security.error.ReplayException;
import com.ecotwins.security.registry.CredentialPolicy;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Thread-safe in-memory {@link ReplayGuard} (FR-019, FR-021, FR-022).
 *
 * <ul>
 *   <li>freshness: timestamp must be within {@code freshnessWindow} and not future-dated;
 *       boundary {@code timestamp == now - window} accepted, {@code timestamp == now} accepted;</li>
 *   <li>replay: {@code (senderId, nonce)} recorded once; duplicates rejected atomically;</li>
 *   <li>boundary cleanup: expired entries removed; capacity bound fails closed.</li>
 * </ul>
 */
public final class InMemoryReplayGuard implements ReplayGuard {

    private final Duration freshnessWindow;
    private final int maxEntries;
    private final Map<String, Instant> seen = new HashMap<>();

    public InMemoryReplayGuard(Duration freshnessWindow, int maxEntries) {
        if (freshnessWindow == null || freshnessWindow.isZero() || freshnessWindow.isNegative()) {
            throw new IllegalArgumentException("freshnessWindow must be positive");
        }
        if (maxEntries <= 0) {
            throw new IllegalArgumentException("maxEntries must be positive");
        }
        this.freshnessWindow = freshnessWindow;
        this.maxEntries = maxEntries;
    }

    @Override
    public synchronized void checkAndRecord(String senderId, String nonce, Instant timestamp, Instant now) {
        if (senderId == null || senderId.isBlank()) {
            throw new ReplayException("senderId required");
        }
        if (nonce == null || nonce.isBlank()) {
            throw new ReplayException("nonce required");
        }
        if (now == null) {
            throw new ReplayException("now required");
        }
        // freshness first; fail closed
        if (!CredentialPolicy.isFresh(timestamp, now, freshnessWindow)) {
            throw new ReplayException("message timestamp outside freshness window or future-dated");
        }
        cleanup(now);
        String key = senderId + " " + nonce;
        if (seen.containsKey(key)) {
            throw new ReplayException("replayed nonce");
        }
        if (seen.size() >= maxEntries) {
            // try to make room; otherwise fail closed
            cleanup(now);
            if (seen.size() >= maxEntries) {
                throw new ReplayException("replay cache capacity exceeded; failing closed");
            }
        }
        Instant expiry = effectiveExpiry(timestamp, now);
        seen.put(key, expiry);
    }

    /** Number of currently retained nonces (for tests). */
    public synchronized int size() {
        return seen.size();
    }

    /** Remove entries whose expiry has passed. */
    public synchronized void cleanup(Instant now) {
        Iterator<Map.Entry<String, Instant>> it = seen.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Instant> e = it.next();
            if (e.getValue().isBefore(now)) {
                it.remove();
            }
        }
    }

    private Instant effectiveExpiry(Instant timestamp, Instant now) {
        Instant base = timestamp.isAfter(now) ? timestamp : now;
        return base.plus(freshnessWindow);
    }
}

