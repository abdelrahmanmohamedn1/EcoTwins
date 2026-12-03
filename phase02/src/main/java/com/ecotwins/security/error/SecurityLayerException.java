package com.ecotwins.security.error;

/**
 * Base unchecked exception for every failure raised by the EcoTwins security layer.
 *
 * <p>All security failures are unchecked so callers cannot accidentally swallow a
 * verification failure. Fail closed: any unexpected condition is surfaced as a
 * subtype of this exception. Messages never contain plaintext sensitive payloads,
 * private key material, keystore passwords, or full stack traces of secrets.
 */
public class SecurityLayerException extends RuntimeException {

    public SecurityLayerException(String message) {
        super(message);
    }

    public SecurityLayerException(String message, Throwable cause) {
        super(message, cause);
    }
}
