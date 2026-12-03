package com.ecotwins.security.signal;

import java.util.Objects;

/**
 * Immutable Signal state (FR-028). Rejected commands leave this unchanged.
 *
 * @param signalId  signal identity
 * @param mode      current operating mode/timing label
 * @param version   monotonic version incremented only on accepted commands
 */
public record SignalState(String signalId, String mode, long version) {

    public SignalState {
        if (signalId == null || signalId.isBlank()) {
            throw new IllegalArgumentException("signalId must be non-blank");
        }
        Objects.requireNonNull(mode, "mode must not be null");
        if (version < 0) {
            throw new IllegalArgumentException("version must be >= 0");
        }
    }

    public static SignalState initial(String signalId, String mode) {
        return new SignalState(signalId, mode, 0);
    }

    public SignalState withMode(String newMode) {
        return new SignalState(signalId, newMode, version + 1);
    }
}
