package com.ecotwins.demo.error;

/** Base Phase 08 error. */
public class DemoException extends RuntimeException {
    public DemoException(String message) { super(message); }
    public DemoException(String message, Throwable cause) { super(message, cause); }
}
