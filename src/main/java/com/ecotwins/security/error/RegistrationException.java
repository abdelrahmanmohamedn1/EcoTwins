package com.ecotwins.security.error;

/** Thrown for registration/key-lifecycle rule violations (duplicate id, unsupported category, invalid transition). */
public class RegistrationException extends SecurityLayerException {

    public RegistrationException(String message) {
        super(message);
    }

    public RegistrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
