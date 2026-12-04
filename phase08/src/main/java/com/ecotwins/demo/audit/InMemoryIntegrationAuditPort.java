package com.ecotwins.demo.audit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Thread-safe append-only in-memory {@link IntegrationAuditPort}. */
public final class InMemoryIntegrationAuditPort implements IntegrationAuditPort {

    private final List<IntegrationAuditEvent> events = new ArrayList<>();

    @Override
    public synchronized void record(IntegrationAuditEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        events.add(event);
    }

    @Override
    public synchronized List<IntegrationAuditEvent> readAll() {
        return Collections.unmodifiableList(new ArrayList<>(events));
    }
}
