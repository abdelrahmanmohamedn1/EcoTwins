package com.ecotwins.security.error;

/** Thrown when ciphertext, tags, or protected content fail integrity verification. */
public class IntegrityException extends SecurityLayerException {

    public IntegrityException(String message) {
        super(message);
    }

    public IntegrityException(String message, Throwable cause) {
        super(message, cause);
    }
}
