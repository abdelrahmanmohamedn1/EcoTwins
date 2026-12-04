package com.ecotwins.demo.scenario;

import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioEvent;
import com.ecotwins.demo.model.ScenarioEventType;
import com.ecotwins.demo.model.ScenarioStage;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioValidationTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private final ScenarioDefinitionValidator validator = new ScenarioDefinitionValidator();

    private ScenarioEvent ev(String id, ScenarioStage stage, ScenarioEventType type, LocalDateTime at, String fixture) {
        return new ScenarioEvent(id, stage, type, at, fixture, Map.of());
    }

    private List<ScenarioEvent> fullEvents() {
        List<ScenarioEvent> ev = new ArrayList<>();
        ev.add(ev("E1", ScenarioStage.TRAFFIC, ScenarioEventType.INGEST_TRAFFIC, T.plusMinutes(1), "fx"));
        ev.add(ev("E2", ScenarioStage.EMISSIONS, ScenarioEventType.REFRESH_EMISSIONS, T.plusMinutes(2), null));
        ev.add(ev("E3", ScenarioStage.FORECAST, ScenarioEventType.RUN_FORECAST, T.plusMinutes(3), null));
        ev.add(ev("E4", ScenarioStage.TRAFFIC_CONTROL, ScenarioEventType.REFRESH_TRAFFIC_CONTROL, T.plusMinutes(4), null));
        ev.add(ev("E5", ScenarioStage.EVALUATION, ScenarioEventType.EVALUATE, T.plusMinutes(5), null));
        return ev;
    }

    private ScenarioDefinition def(List<ScenarioEvent> events) {
        return new ScenarioDefinition("SCN-T", "name", "d", T, List.of(), Map.of(), events, false, false);
    }

    @Test
    void validPasses() {
        validator.validate(def(fullEvents()));
    }

    @Test
    void rejectsBlankIdAndName() {
        assertThrows(ScenarioException.class, () -> new ScenarioDefinition(" ", "n", "d", T, List.of(), Map.of(), fullEvents(), false, false));
    }

    @Test
    void rejectsEmptyEvents() {
        assertThrows(ScenarioException.class, () -> validator.validate(def(List.of())));
    }

    @Test
    void rejectsDuplicateEventIds() {
        List<ScenarioEvent> ev = fullEvents();
        ev.set(1, ev("E1", ScenarioStage.EMISSIONS, ScenarioEventType.REFRESH_EMISSIONS, T.plusMinutes(2), null));
        // constructor itself rejects duplicate ids
        assertThrows(ScenarioException.class, () -> def(ev));
    }

    @Test
    void rejectsUnsorted() {
        List<ScenarioEvent> ev = fullEvents();
        // swap first two to break order; build raw list then validate raw
        List<ScenarioEvent> unsorted = new ArrayList<>(ev);
        ScenarioEvent a = unsorted.get(0);
        unsorted.set(0, unsorted.get(1));
        unsorted.set(1, a);
        assertThrows(ScenarioException.class, () -> validator.validateEvents(unsorted));
    }

    @Test
    void rejectsStageTypeMismatch() {
        List<ScenarioEvent> ev = fullEvents();
        ev.set(0, ev("E1", ScenarioStage.TRAFFIC_CONTROL, ScenarioEventType.INGEST_TRAFFIC, T.plusMinutes(1), "fx"));
        assertThrows(ScenarioException.class, () -> validator.validateEvents(ev));
    }

    @Test
    void rejectsMissingStages() {
        List<ScenarioEvent> ev = new ArrayList<>(fullEvents());
        ev.removeIf(e -> e.type() == ScenarioEventType.EVALUATE); // remove EVALUATION
        assertThrows(ScenarioException.class, () -> validator.validate(def(ev)));
    }

    @Test
    void rejectsBlankFixtureWhereRequired() {
        // blank fixture rejected by event itself
        assertThrows(IllegalArgumentException.class,
                () -> ev("E-EM", ScenarioStage.EMERGENCY, ScenarioEventType.SUBMIT_EMERGENCY, T.plusMinutes(4).plusSeconds(1), " "));
        // SUBMIT_EMERGENCY requires a nonblank fixture id
        List<ScenarioEvent> ev = fullEvents();
        ev.add(4, ev("E-EM", ScenarioStage.EMERGENCY, ScenarioEventType.SUBMIT_EMERGENCY, T.plusMinutes(4).plusSeconds(1), null));
        assertThrows(ScenarioException.class, () -> validator.validateEvents(ev));
    }

    @Test
    void rejectsIncompatibleConfiguration() {
        ScenarioDefinition d = new ScenarioDefinition("SCN-T", "n", "d", T, List.of(),
                Map.of("startSimulatedTime", "x"), fullEvents(), false, false);
        assertThrows(ScenarioException.class, () -> validator.validate(d));
    }
}
