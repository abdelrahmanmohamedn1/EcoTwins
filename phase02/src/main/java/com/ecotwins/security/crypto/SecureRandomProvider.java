package com.ecotwins.security.crypto;

import java.security.SecureRandom;
import java.util.UUID;

/**
 * CSPRNG source for fresh keys, IVs, nonces, ids, and one-time numbers (FR-009).
 * Wraps {@link SecureRandom}; thread-safe.
 */
public final class SecureRandomProvider {

    private final SecureRandom secureRandom;

    public SecureRandomProvider() {
        this(new SecureRandom());
    }

    public SecureRandomProvider(SecureRandom secureRandom) {
        if (secureRandom == null) {
            throw new IllegalArgumentException("secureRandom must not be null");
        }
        this.secureRandom = secureRandom;
    }

    /** Fresh random bytes of exactly {@code length}. */
    public byte[] randomBytes(int length) {
        if (length < 0) {
            throw new IllegalArgumentException("length must be >= 0");
        }
        byte[] out = new byte[length];
        secureRandom.nextBytes(out);
        return out;
    }

    /** Random identifier / one-time number as a UUID string. */
    public String randomId() {
        return UUID.randomUUID().toString();
    }
}
