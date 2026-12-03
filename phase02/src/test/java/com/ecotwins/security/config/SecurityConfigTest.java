package com.ecotwins.security.config;

import com.ecotwins.security.error.SecurityConfigurationException;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecurityConfigTest {

    @Test
    void defaults() {
        SecurityConfig c = SecurityConfig.defaults();
        assertEquals(Duration.ofMinutes(5), c.freshnessWindow());
        assertEquals(Path.of("audit", "security-audit.log"), c.auditLogPath());
        assertEquals(Path.of("keys", "ecotwins.p12"), c.keyStorePath());
        assertEquals("ECOTWINS_KEYSTORE_PASSWORD", c.keyStorePasswordEnvVar());
        assertEquals(100_000, c.replayCacheMaxEntries());
    }

    @Test
    void validation() {
        assertThrows(SecurityConfigurationException.class, () -> new SecurityConfig(Duration.ZERO, Path.of("a"), Path.of("k"), "E", 1));
        assertThrows(SecurityConfigurationException.class, () -> new SecurityConfig(Duration.ofMinutes(-1), Path.of("a"), Path.of("k"), "E", 1));
        assertThrows(SecurityConfigurationException.class, () -> new SecurityConfig(Duration.ofMinutes(5), Path.of("a"), Path.of("k"), " ", 1));
        assertThrows(SecurityConfigurationException.class, () -> new SecurityConfig(Duration.ofMinutes(5), Path.of("a"), Path.of("k"), "E", 0));
        assertThrows(SecurityConfigurationException.class, () -> new SecurityConfig(Duration.ofMinutes(5), Path.of("a"), Path.of("k"), "E", -5));
    }
}
