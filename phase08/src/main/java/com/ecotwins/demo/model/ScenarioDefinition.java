package com.ecotwins.demo.model;

import com.ecotwins.demo.error.ScenarioException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Deterministic scenario definition.
 *
 * <p>Events are sorted by {@code at} then {@code eventId}; event ids are unique.
 * Lists/maps are immutable copies.
 *
 * @param scenarioId             nonblank id
 * @param name                   nonblank name
 * @param description            description (never exposes sensitive incident detail)
 * @param startSimulatedTime     non-null simulated start
 * @param assumptions            immutable assumptions
 * @param configuration          immutable configuration
 * @param events                 immutable sorted events
 * @param includesEmergency      whether EMERGENCY/RESCUE stages are included
 * @param includesSecurityRejection whether the scenario exercises a security rejection
 */
public record ScenarioDefinition(
        String scenarioId,
        String name,
        String description,
        LocalDateTime startSimulatedTime,
        List<String> assumptions,
        Map<String, String> configuration,
        List<ScenarioEvent> events,
        boolean includesEmergency,
        boolean includesSecurityRejection) {

    public static final Comparator<ScenarioEvent> EVENT_ORDER =
            Comparator.comparing(ScenarioEvent::at).thenComparing(ScenarioEvent::eventId);

    public ScenarioDefinition {
        Objects.requireNonNull(scenarioId, "scenarioId must not be null");
        if (scenarioId.isBlank()) {
            throw new ScenarioException("scenarioId must be nonblank");
        }
        Objects.requireNonNull(name, "name must not be null");
        if (name.isBlank()) {
            throw new ScenarioException("name must be nonblank");
        }
        if (description == null) {
            description = "";
        }
        Objects.requireNonNull(startSimulatedTime, "startSimulatedTime must not be null");

        List<String> assumptionCopy = new ArrayList<>();
        if (assumptions != null) {
            assumptionCopy.addAll(assumptions);
        }
        assumptions = Collections.unmodifiableList(assumptionCopy);

        Map<String, String> configCopy = new LinkedHashMap<>();
        if (configuration != null) {
            configCopy.putAll(configuration);
        }
        configuration = Collections.unmodifiableMap(configCopy);

        Objects.requireNonNull(events, "events must not be null");
        List<ScenarioEvent> eventCopy = new ArrayList<>(events);
        for (int i = 0; i < eventCopy.size(); i++) {
            Objects.requireNonNull(eventCopy.get(i), "event must not be null");
        }
        Set<String> ids = new LinkedHashSet<>();
        for (ScenarioEvent e : eventCopy) {
            if (!ids.add(e.eventId())) {
                throw new ScenarioException("duplicate event id: " + e.eventId());
            }
        }
        // reject unsorted events; definition guarantees sorted order by (at, eventId)
        for (int i = 1; i < eventCopy.size(); i++) {
            if (EVENT_ORDER.compare(eventCopy.get(i - 1), eventCopy.get(i)) > 0) {
                throw new ScenarioException("events must be sorted by at then eventId");
            }
        }
        events = Collections.unmodifiableList(eventCopy);
    }

    /**
     * Stages derived from events, in canonical stage order.
     */
    public Set<ScenarioStage> requiredStages() {
        Set<ScenarioStage> stages = EnumSet.noneOf(ScenarioStage.class);
        stages.add(ScenarioStage.SETUP);
        for (ScenarioEvent e : events) {
            stages.add(e.stage());
        }
        return stages;
    }
}
