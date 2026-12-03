package com.ecotwins.security.replay;

import com.ecotwins.security.error.ReplayException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryReplayGuardTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void expiryCleanupRemovesOldEntries() {
        InMemoryReplayGuard guard = new InMemoryReplayGuard(Duration.ofMinutes(5), 1000);
        guard.checkAndRecord("s", "n", NOW, NOW);
        assertEquals(1, guard.size());
        guard.cleanup(NOW.plus(Duration.ofMinutes(10)));
        assertEquals(0, guard.size());
    }

    @Test
    void concurrentDistinctNoncesFromOneSenderAccepted() throws Exception {
        InMemoryReplayGuard guard = new InMemoryReplayGuard(Duration.ofMinutes(5), 100_000);
        int n = 200;
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        AtomicInteger accepted = new AtomicInteger();
        for (int i = 0; i < n; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                try {
                    start.await();
                    guard.checkAndRecord("sender", "nonce-" + idx, NOW, NOW);
                    accepted.incrementAndGet();
                } catch (Exception e) {
                    // ignore
                }
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        pool.shutdownNow();
        assertEquals(n, accepted.get());
    }

    @Test
    void concurrentDuplicateNoncesAcceptExactlyOne() throws Exception {
        InMemoryReplayGuard guard = new InMemoryReplayGuard(Duration.ofMinutes(5), 100_000);
        int n = 100;
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        AtomicInteger accepted = new AtomicInteger();
        Set<String> winners = ConcurrentHashMap.newKeySet();
        for (int i = 0; i < n; i++) {
            futures.add(pool.submit(() -> {
                try {
                    start.await();
                    guard.checkAndRecord("sender", "same-nonce", NOW, NOW);
                    accepted.incrementAndGet();
                    winners.add(Thread.currentThread().getName());
                } catch (ReplayException e) {
                    // rejected duplicate
                } catch (Exception e) {
                    // ignore
                }
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        pool.shutdownNow();
        assertEquals(1, accepted.get());
    }

    @Test
    void capacityLimitsFailClosed() {
        InMemoryReplayGuard guard = new InMemoryReplayGuard(Duration.ofMinutes(5), 2);
        guard.checkAndRecord("s", "n1", NOW, NOW);
        guard.checkAndRecord("s", "n2", NOW, NOW);
        // capacity reached; cannot clean (nothing expired) => fail closed
        assertThrows(ReplayException.class, () -> guard.checkAndRecord("s", "n3", NOW, NOW));
    }

    @Test
    void capacityReclaimsExpiredEntries() {
        InMemoryReplayGuard guard = new InMemoryReplayGuard(Duration.ofMinutes(5), 2);
        guard.checkAndRecord("s", "n1", NOW, NOW);
        guard.checkAndRecord("s", "n2", NOW, NOW);
        Instant later = NOW.plus(Duration.ofMinutes(10)); // old entries expired
        // note: 'later' message itself must be fresh wrt 'later'
        assertTrue(true);
        guard.checkAndRecord("s", "n3", later, later); // should reclaim space
    }
}
