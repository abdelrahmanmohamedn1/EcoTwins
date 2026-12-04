package com.ecotwins.demo.error;

/** Invalid scenario definition, transition or unavailable prior-phase action. */
public class ScenarioException extends DemoException {
    public ScenarioException(String message) { super(message); }
    public ScenarioException(String message, Throwable cause) { super(message, cause); }
}
