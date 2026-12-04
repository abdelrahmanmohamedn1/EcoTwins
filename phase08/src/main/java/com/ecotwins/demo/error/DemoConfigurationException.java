package com.ecotwins.demo.error;

/** Invalid Phase 08 configuration. */
public class DemoConfigurationException extends DemoException {
    public DemoConfigurationException(String message) { super(message); }
    public DemoConfigurationException(String message, Throwable cause) { super(message, cause); }
}
