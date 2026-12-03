package com.ecotwins.security.error;

/** Thrown when an authenticated actor lacks authority for an operation (e.g. non-Administrator, non-Signal-Controller). */
public class AuthorizationException extends SecurityLayerException {

    public AuthorizationException(String message) {
        super(message);
    }

    public AuthorizationException(String message, Throwable cause) {
        super(message, cause);
    }
}
