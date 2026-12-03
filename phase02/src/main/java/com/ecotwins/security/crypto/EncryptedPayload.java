package com.ecotwins.security.crypto;

import java.util.Arrays;
import java.util.Objects;

/**
 * Result of hybrid encryption (FR-012, FR-014).
 *
 * @param wrappedKey  AES-256 content key wrapped with recipient RSA-2048 OAEP-SHA-256 public key
 * @param iv          fresh random 12-byte AES-GCM IV
 * @param ciphertext  AES-256-GCM ciphertext with appended 128-bit authentication tag
 */
public record EncryptedPayload(byte[] wrappedKey, byte[] iv, byte[] ciphertext) {

    public EncryptedPayload {
        Objects.requireNonNull(wrappedKey, "wrappedKey must not be null");
        Objects.requireNonNull(iv, "iv must not be null");
        Objects.requireNonNull(ciphertext, "ciphertext must not be null");
        wrappedKey = wrappedKey.clone();
        iv = iv.clone();
        ciphertext = ciphertext.clone();
    }

    @Override
    public byte[] wrappedKey() {
        return wrappedKey.clone();
    }

    @Override
    public byte[] iv() {
        return iv.clone();
    }

    @Override
    public byte[] ciphertext() {
        return ciphertext.clone();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EncryptedPayload other)) {
            return false;
        }
        return java.security.MessageDigest.isEqual(wrappedKey, other.wrappedKey)
                && java.security.MessageDigest.isEqual(iv, other.iv)
                && java.security.MessageDigest.isEqual(ciphertext, other.ciphertext);
    }

    @Override
    public int hashCode() {
        int result = Arrays.hashCode(wrappedKey);
        result = 31 * result + Arrays.hashCode(iv);
        result = 31 * result + Arrays.hashCode(ciphertext);
        return result;
    }
}
