package com.ecotwins.security.error;

/** Thrown when a message/decision/command is stale (outside freshness window) or replayed. */
public class ReplayException extends SecurityLayerException {

    public ReplayException(String message) {
        super(message);
    }

    public ReplayException(String message, Throwable cause) {
        super(message, cause);
    }
}
