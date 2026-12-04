package com.ecotwins.demo.error;

/** A view source could not supply data. */
public class SourceUnavailableException extends DemoException {
    public SourceUnavailableException(String message) { super(message); }
    public SourceUnavailableException(String message, Throwable cause) { super(message, cause); }
}
