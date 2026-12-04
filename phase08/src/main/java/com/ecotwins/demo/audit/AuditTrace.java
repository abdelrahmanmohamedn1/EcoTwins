package com.ecotwins.demo.audit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Traceable audit view for a run.
 *
 * @param runId          run id
 * @param events         immutable events
 * @param causationLinks immutable causation id -> children links
 * @param complete       chain intact
 */
public record AuditTrace(
        String runId,
        List<IntegrationAuditEvent> events,
        Map<String, List<String>> causationLinks,
        boolean complete) {

    public AuditTrace {
        Objects.requireNonNull(runId, "runId must not be null");
        List<IntegrationAuditEvent> eventCopy = new ArrayList<>();
        if (events != null) {
            eventCopy.addAll(events);
        }
        events = Collections.unmodifiableList(eventCopy);

        Map<String, List<String>> linkCopy = new LinkedHashMap<>();
        if (causationLinks != null) {
            for (Map.Entry<String, List<String>> e : causationLinks.entrySet()) {
                List<String> v = new ArrayList<>();
                if (e.getValue() != null) {
                    v.addAll(e.getValue());
                }
                linkCopy.put(e.getKey(), Collections.unmodifiableList(v));
            }
        }
        causationLinks = Collections.unmodifiableMap(linkCopy);
    }
}
