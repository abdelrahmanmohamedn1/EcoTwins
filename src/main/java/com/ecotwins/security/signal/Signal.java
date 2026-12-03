package com.ecotwins.security.signal;

/** A hypothetical traffic Signal that obeys only verified Signal Commands (FR-026, FR-028). */
public interface Signal {

    String getId();

    SignalState getState();

    /** Apply only if {@code command} verifies; otherwise leave state unchanged. Returns whether applied. */
    boolean apply(SignalCommand command);
}
