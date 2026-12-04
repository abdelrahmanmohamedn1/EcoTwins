package com.ecotwins.demo.audit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Builds {@link AuditTrace} from a run's events: links causation ids, detects
 * missing links, sets {@code complete} only when the chain is intact.
 */
public final class RunTraceService {

    public AuditTrace build(String runId, IntegrationAuditPort port) {
        Objects.requireNonNull(port, "port must not be null");
        List<IntegrationAuditEvent> events = new ArrayList<>();
        for (IntegrationAuditEvent e : port.readAll()) {
            if (Objects.equals(runId, e.runId())) {
                events.add(e);
            }
        }
        events.sort(Comparator.comparing(IntegrationAuditEvent::eventId));
        return assemble(runId, events);
    }

    public AuditTrace assemble(String runId, List<IntegrationAuditEvent> events) {
        List<IntegrationAuditEvent> ordered = new ArrayList<>(events);
        ordered.sort(Comparator.comparing(IntegrationAuditEvent::eventId));

        Set<String> ids = new LinkedHashSet<>();
        for (IntegrationAuditEvent e : ordered) {
            ids.add(e.eventId());
        }

        Map<String, List<String>> links = new LinkedHashMap<>();
        boolean complete = true;

        // every event id must be unique
        if (ids.size() != ordered.size()) {
            complete = false;
        }

        for (IntegrationAuditEvent e : ordered) {
            String cause = e.causationId();
            if (cause != null && !cause.isBlank()) {
                // missing causation target -> incomplete
                if (!ids.contains(cause)) {
                    complete = false;
                }
                links.computeIfAbsent(cause, k -> new ArrayList<>()).add(e.eventId());
            }
            if (e.eventId() == null || e.eventId().isBlank()) {
                complete = false;
            }
        }

        // hmm: a scenario-start anchor with no incoming links is fine; require first event has no dangling cause
        return new AuditTrace(runId, ordered, links, complete);
    }
}
