package com.ecotwins.security.error;

/** Thrown when security configuration is invalid or required secrets are missing (fail closed). */
public class SecurityConfigurationException extends SecurityLayerException {

    public SecurityConfigurationException(String message) {
        super(message);
    }

    public SecurityConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
