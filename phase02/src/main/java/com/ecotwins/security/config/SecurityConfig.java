package com.ecotwins.security.config;

import com.ecotwins.security.error.SecurityConfigurationException;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

/**
 * Security-layer configuration (FR-033).
 *
 * @param freshnessWindow       maximum age of a message/decision timestamp; positive, default 5 minutes
 * @param auditLogPath          append-only JSONL audit log; default {@code audit/security-audit.log}
 * @param keyStorePath          PKCS12 keystore location; default {@code keys/ecotwins.p12}
 * @param keyStorePasswordEnvVar environment variable holding the keystore password; default {@code ECOTWINS_KEYSTORE_PASSWORD}
 * @param replayCacheMaxEntries bound on remembered nonces for replay protection; default 100000
 */
public record SecurityConfig(
        Duration freshnessWindow,
        Path auditLogPath,
        Path keyStorePath,
        String keyStorePasswordEnvVar,
        int replayCacheMaxEntries) {

    public static final Duration DEFAULT_FRESHNESS_WINDOW = Duration.ofMinutes(5);
    public static final Path DEFAULT_AUDIT_LOG_PATH = Path.of("audit", "security-audit.log");
    public static final Path DEFAULT_KEY_STORE_PATH = Path.of("keys", "ecotwins.p12");
    public static final String DEFAULT_KEY_STORE_PASSWORD_ENV_VAR = "ECOTWINS_KEYSTORE_PASSWORD";
    public static final int DEFAULT_REPLAY_CACHE_MAX_ENTRIES = 100_000;

    public SecurityConfig {
        Objects.requireNonNull(freshnessWindow, "freshnessWindow must not be null");
        if (freshnessWindow.isZero() || freshnessWindow.isNegative()) {
            throw new SecurityConfigurationException("freshnessWindow must be positive");
        }
        Objects.requireNonNull(auditLogPath, "auditLogPath must not be null");
        Objects.requireNonNull(keyStorePath, "keyStorePath must not be null");
        if (keyStorePasswordEnvVar == null || keyStorePasswordEnvVar.isBlank()) {
            throw new SecurityConfigurationException("keyStorePasswordEnvVar must be non-blank");
        }
        if (replayCacheMaxEntries <= 0) {
            throw new SecurityConfigurationException("replayCacheMaxEntries must be positive");
        }
    }

    /** Validated defaults per the Phase 02 checklist. */
    public static SecurityConfig defaults() {
        return new SecurityConfig(
                DEFAULT_FRESHNESS_WINDOW,
                DEFAULT_AUDIT_LOG_PATH,
                DEFAULT_KEY_STORE_PATH,
                DEFAULT_KEY_STORE_PASSWORD_ENV_VAR,
                DEFAULT_REPLAY_CACHE_MAX_ENTRIES);
    }

    /** Copy with a different freshness window. */
    public SecurityConfig withFreshnessWindow(Duration window) {
        return new SecurityConfig(window, auditLogPath, keyStorePath, keyStorePasswordEnvVar, replayCacheMaxEntries);
    }

    /** Copy with a different audit log path. */
    public SecurityConfig withAuditLogPath(Path path) {
        return new SecurityConfig(freshnessWindow, path, keyStorePath, keyStorePasswordEnvVar, replayCacheMaxEntries);
    }

    /** Copy with a different keystore path. */
    public SecurityConfig withKeyStorePath(Path path) {
        return new SecurityConfig(freshnessWindow, auditLogPath, path, keyStorePasswordEnvVar, replayCacheMaxEntries);
    }

    /** Copy with a different replay cache bound. */
    public SecurityConfig withReplayCacheMaxEntries(int maxEntries) {
        return new SecurityConfig(freshnessWindow, auditLogPath, keyStorePath, keyStorePasswordEnvVar, maxEntries);
    }
}
