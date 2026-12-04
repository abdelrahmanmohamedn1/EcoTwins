package com.ecotwins.demo.model;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One deterministic scenario event.
 *
 * @param eventId   nonblank unique event id
 * @param stage     non-null stage
 * @param type      non-null event type
 * @param at        non-null simulated time
 * @param fixtureId nullable fixture id
 * @param parameters immutable string map
 */
public record ScenarioEvent(
        String eventId,
        ScenarioStage stage,
        ScenarioEventType type,
        LocalDateTime at,
        String fixtureId,
        Map<String, String> parameters) {

    public ScenarioEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        if (eventId.isBlank()) {
            throw new IllegalArgumentException("eventId must be nonblank");
        }
        Objects.requireNonNull(stage, "stage must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(at, "at must not be null");
        if (fixtureId != null && fixtureId.isBlank()) {
            throw new IllegalArgumentException("fixtureId must be nonblank when present");
        }
        Map<String, String> copy = new LinkedHashMap<>();
        if (parameters != null) {
            for (Map.Entry<String, String> e : parameters.entrySet()) {
                if (e.getKey() == null) {
                    throw new IllegalArgumentException("parameter key must not be null");
                }
                copy.put(e.getKey(), e.getValue());
            }
        }
        parameters = java.util.Collections.unmodifiableMap(copy);
    }
}
