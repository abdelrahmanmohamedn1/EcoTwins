package com.ecotwins.demo.audit;

import com.ecotwins.demo.error.DemoException;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Deterministic audit id generator: {@code AUD-<runId>-<six-digit-sequence>}.
 * Rejects duplicate ids. One instance per run.
 */
public final class AuditIdGenerator {

    private final String runId;
    private int sequence = 0;
    private final Set<String> issued = new HashSet<>();

    public AuditIdGenerator(String runId) {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("runId must be nonblank");
        }
        this.runId = runId;
    }

    /** Next deterministic id. */
    public synchronized String next() {
        sequence += 1;
        String id = "AUD-" + runId + "-" + String.format(Locale.ROOT, "%06d", sequence);
        if (!issued.add(id)) {
            throw new DemoException("duplicate audit id: " + id);
        }
        return id;
    }

    public int current() {
        return sequence;
    }
}
