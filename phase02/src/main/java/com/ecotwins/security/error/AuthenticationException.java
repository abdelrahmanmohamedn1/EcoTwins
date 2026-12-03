package com.ecotwins.security.error;

/** Thrown when sender identity cannot be authenticated (unknown sender, inactive sender, bad signature). */
public class AuthenticationException extends SecurityLayerException {

    public AuthenticationException(String message) {
        super(message);
    }

    public AuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}
