package com.ecotwins.demo.scenario;

import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioEvent;
import com.ecotwins.demo.model.ScenarioStage;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Validates scenario definitions. Throws {@link ScenarioException}; never partially applies.
 */
public final class ScenarioDefinitionValidator {

    /** Stages always required for a runnable scenario. */
    public static final Set<ScenarioStage> REQUIRED_CORE_STAGES = EnumSet.of(
            ScenarioStage.SETUP, ScenarioStage.TRAFFIC, ScenarioStage.EMISSIONS,
            ScenarioStage.FORECAST, ScenarioStage.TRAFFIC_CONTROL, ScenarioStage.EVALUATION);

    /** Configuration keys reserved by the scenario model (conflict = incompatible). */
    public static final Set<String> RESERVED_CONFIG_KEYS = Set.of(
            "startSimulatedTime", "scenarioId", "name", "events");

    public void validate(ScenarioDefinition definition) {
        if (definition == null) {
            throw new ScenarioException("scenario definition must not be null");
        }
        if (definition.scenarioId() == null || definition.scenarioId().isBlank()) {
            throw new ScenarioException("scenario id must be nonblank");
        }
        if (definition.name() == null || definition.name().isBlank()) {
            throw new ScenarioException("scenario name must be nonblank");
        }
        List<ScenarioEvent> events = definition.events();
        if (events == null || events.isEmpty()) {
            throw new ScenarioException("scenario must have at least one event");
        }
        validateEvents(events);
        validateConfiguration(definition);

        Set<ScenarioStage> present = definition.requiredStages();
        List<String> missing = new ArrayList<>();
        for (ScenarioStage required : requiredStages(definition)) {
            if (!present.contains(required)) {
                missing.add(required.name());
            }
        }
        if (!missing.isEmpty()) {
            throw new ScenarioException("missing required stages: " + missing);
        }
    }

    public void validateEvents(List<ScenarioEvent> events) {
        // unique + sorted + mapping + fixture checks on raw list
        Set<String> ids = new java.util.HashSet<>();
        for (int i = 0; i < events.size(); i++) {
            ScenarioEvent e = events.get(i);
            if (e == null) {
                throw new ScenarioException("event must not be null");
            }
            if (e.eventId() == null || e.eventId().isBlank()) {
                throw new ScenarioException("event id must be nonblank");
            }
            if (!ids.add(e.eventId())) {
                throw new ScenarioException("duplicate event id: " + e.eventId());
            }
            if (e.stage() != e.type().stage()) {
                throw new ScenarioException("event " + e.eventId() + " stage " + e.stage()
                        + " incompatible with type " + e.type() + " (expects " + e.type().stage() + ")");
            }
            if (e.type().requiresFixture() && (e.fixtureId() == null || e.fixtureId().isBlank())) {
                throw new ScenarioException("event " + e.eventId() + " type " + e.type() + " requires nonblank fixture id");
            }
            if (i > 0) {
                ScenarioEvent prev = events.get(i - 1);
                if (ScenarioDefinition.EVENT_ORDER.compare(prev, e) > 0) {
                    throw new ScenarioException("events must be sorted by at then eventId");
                }
            }
        }
    }

    public Set<ScenarioStage> requiredStages(ScenarioDefinition definition) {
        Set<ScenarioStage> required = EnumSet.copyOf(REQUIRED_CORE_STAGES);
        if (definition.includesEmergency()) {
            required.add(ScenarioStage.EMERGENCY);
            required.add(ScenarioStage.RESCUE);
        }
        return required;
    }

    private void validateConfiguration(ScenarioDefinition definition) {
        for (java.util.Map.Entry<String, String> e : definition.configuration().entrySet()) {
            if (e.getKey() == null || e.getKey().isBlank()) {
                throw new ScenarioException("configuration key must be nonblank");
            }
            if (RESERVED_CONFIG_KEYS.contains(e.getKey())) {
                throw new ScenarioException("incompatible configuration key: " + e.getKey());
            }
        }
    }
}
