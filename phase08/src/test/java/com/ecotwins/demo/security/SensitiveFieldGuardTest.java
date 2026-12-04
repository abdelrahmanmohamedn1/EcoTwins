package com.ecotwins.demo.security;

import com.ecotwins.demo.error.DemoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SensitiveFieldGuardTest {

    @Test
    void everyForbiddenTokenDetectedInKey() {
        for (String token : SensitiveFieldGuard.FORBIDDEN_TOKENS) {
            // reconstruct readable form for tokens
            String key = switch (token) {
                case "privatekey" -> "privateKey";
                case "wrappedkey" -> "wrappedKey";
                default -> token;
            };
            assertTrue(SensitiveFieldGuard.isSensitiveKey(key), "token should be sensitive: " + key);
            assertTrue(SensitiveFieldGuard.isSensitiveKey("x-" + key + "-y"), "embedded token: " + key);
        }
        // literal token names from the spec
        assertTrue(SensitiveFieldGuard.isSensitiveKey("description"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("payload"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("privateKey"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("signature"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("ciphertext"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("secret"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("credential"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("wrappedKey"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("iv"));
    }

    @Test
    void ivStandaloneButNotInsideActiveOrReceived() {
        assertTrue(SensitiveFieldGuard.isSensitiveKey("iv"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("wrappedIV"));
        assertTrue(SensitiveFieldGuard.isSensitiveKey("iv_bytes"));
        // benign fields containing letters i,v must pass
        assertFalse(SensitiveFieldGuard.isSensitiveKey("activeEmergencyId"));
        assertFalse(SensitiveFieldGuard.isSensitiveKey("receivedSimulatedAt"));
        assertFalse(SensitiveFieldGuard.isSensitiveKey("active"));
        assertFalse(SensitiveFieldGuard.isSensitiveKey("resolved"));
    }

    @Test
    void benignFieldsPass() {
        assertFalse(SensitiveFieldGuard.isSensitiveKey("segmentId"));
        assertFalse(SensitiveFieldGuard.isSensitiveKey("severity"));
        assertFalse(SensitiveFieldGuard.isSensitiveKey("commandId"));
        assertFalse(SensitiveFieldGuard.isSensitiveKey("averageSpeedKph"));
        assertFalse(SensitiveFieldGuard.isSensitiveKey("congestionLevel"));
        assertFalse(SensitiveFieldGuard.isSensitiveKey("activeEmergencyId"));
    }

    @Test
    void sanitizeRemovesSensitiveText() {
        String out = SensitiveFieldGuard.sanitize("error: secret=topsecret payload=abc signature=xyz ciphertext=zzz");
        assertFalse(out.toLowerCase().contains("topsecret"));
        assertFalse(out.toLowerCase().contains("abc"));
        assertFalse(SensitiveFieldGuard.isSensitiveKey(out));
        SensitiveFieldGuard.requireRedacted(out); // must not throw
    }

    @Test
    void sanitizeRemovesPemBlocks() {
        String pem = "-----BEGIN PRIVATE KEY-----\nAAAA\n-----END PRIVATE KEY-----";
        String out = SensitiveFieldGuard.sanitize("key: " + pem);
        assertFalse(out.contains("AAAA"));
    }

    @Test
    void requireRedactedThrowsOnForbidden() {
        assertThrows(DemoException.class, () -> SensitiveFieldGuard.requireRedacted("contains signature"));
        assertThrows(DemoException.class, () -> SensitiveFieldGuard.requireRedacted("the secret value"));
    }

    @Test
    void sanitizeAndRequireWorks() {
        String out = SensitiveFieldGuard.sanitizeAndRequire("payload=secret-data trailing");
        assertFalse(SensitiveFieldGuard.isSensitiveKey(out));
    }
}
