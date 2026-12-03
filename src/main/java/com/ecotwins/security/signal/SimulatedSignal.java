package com.ecotwins.security.signal;

/**
 * Simulated Signal holding immutable {@link SignalState} (FR-028).
 * {@link #apply} changes state only if {@link SignalCommandVerifier} approves; rejected commands leave prior state.
 */
public final class SimulatedSignal implements Signal {

    private final String id;
    private final SignalCommandVerifier verifier;
    private volatile SignalState state;

    public SimulatedSignal(String id, SignalState initialState, SignalCommandVerifier verifier) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must be non-blank");
        }
        this.id = id;
        this.state = initialState;
        this.verifier = verifier;
    }

    public SimulatedSignal(String id, String initialMode, SignalCommandVerifier verifier) {
        this(id, SignalState.initial(id, initialMode), verifier);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public SignalState getState() {
        return state;
    }

    @Override
    public synchronized boolean apply(SignalCommand command) {
        if (command == null) {
            return false;
        }
        if (!id.equals(command.signalId())) {
            return false; // command targets a different signal; no effect
        }
        if (!verifier.verify(command)) {
            return false; // unchanged
        }
        state = state.withMode(command.commandType());
        return true;
    }
}
