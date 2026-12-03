package com.ecotwins.security;

import com.ecotwins.security.config.SecurityConfig;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.messaging.ProtectedMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T069 / SC-011: 95% of 100 protected-message verifications complete within 250 ms in the local test environment.
 */
class VerificationPerformanceTest {

    @TempDir
    Path tempDir;

    @Test
    void p95Under250ms() {
        SecurityConfig config = SecurityConfig.defaults().withAuditLogPath(tempDir.resolve("audit.log"));
        TrustService ts = TrustService.withInMemoryKeys(config, "controller");
        ts.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        ts.register("recipient", SenderCategory.ADMINISTRATOR);
        byte[] payload = "sensor reading payload".getBytes(StandardCharsets.UTF_8);

        int n = 100;
        List<ProtectedMessage> messages = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            messages.add(ts.protect("sender", "recipient", MessageType.SENSOR_READING, payload));
        }

        List<Long> timingsNanos = new ArrayList<>(n);
        for (ProtectedMessage m : messages) {
            long start = System.nanoTime();
            ts.verify(m);
            long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
            timingsNanos.add(elapsedMs);
        }

        Collections.sort(timingsNanos);
        long p95 = timingsNanos.get((int) Math.ceil(0.95 * n) - 1);
        assertTrue(p95 < 250, "p95 verification time was " + p95 + " ms; expected < 250 ms. timings(ms)=" + timingsNanos);
    }
}
