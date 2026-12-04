package com.ecotwins.demo.model;

import com.ecotwins.demo.error.ScenarioException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioModelTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 1, 8, 0);

    private ScenarioEvent ev(String id, LocalDateTime at, ScenarioEventType type, ScenarioStage stage) {
        return new ScenarioEvent(id, stage, type, at, null, Map.of());
    }

    private ScenarioDefinition def(List<ScenarioEvent> events) {
        return new ScenarioDefinition("SCN-TEST", "name", "desc", T0, List.of(), Map.of(), events, false, false);
    }

    @Test
    void eventsSortedByAtThenId() {
        List<ScenarioEvent> events = new ArrayList<>(List.of(
                ev("B", T0.plusMinutes(1), ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC),
                ev("A", T0.plusMinutes(1), ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC),
                ev("C", T0, ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC)));
        events.sort(ScenarioDefinition.EVENT_ORDER);
        ScenarioDefinition d = def(events);
        assertEquals(List.of("C", "A", "B"), d.events().stream().map(ScenarioEvent::eventId).toList());
    }

    @Test
    void unsortedEventsRejected() {
        List<ScenarioEvent> events = List.of(
                ev("A", T0.plusMinutes(1), ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC),
                ev("B", T0, ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC));
        assertThrows(ScenarioException.class, () -> def(events));
    }

    @Test
    void duplicateEventIdsRejected() {
        List<ScenarioEvent> events = List.of(
                ev("A", T0, ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC),
                ev("A", T0.plusMinutes(1), ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC));
        assertThrows(ScenarioException.class, () -> def(events));
    }

    @Test
    void blankIdsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ev(" ", T0, ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC));
        assertThrows(ScenarioException.class, () -> new ScenarioDefinition(" ", "n", "d", T0, List.of(), Map.of(), List.of(), false, false));
    }

    @Test
    void stageDerivation() {
        ScenarioDefinition d = def(List.of(
                ev("A", T0, ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC),
                ev("B", T0.plusMinutes(1), ScenarioEventType.EVALUATE, ScenarioStage.EVALUATION)));
        assertTrue(d.requiredStages().contains(ScenarioStage.SETUP));
        assertTrue(d.requiredStages().contains(ScenarioStage.TRAFFIC));
        assertTrue(d.requiredStages().contains(ScenarioStage.EVALUATION));
    }

    @Test
    void stageMapping() {
        assertEquals(ScenarioStage.TRAFFIC, ScenarioEventType.INGEST_TRAFFIC.stage());
        assertEquals(ScenarioStage.EMISSIONS, ScenarioEventType.REFRESH_EMISSIONS.stage());
        assertEquals(ScenarioStage.FORECAST, ScenarioEventType.RUN_FORECAST.stage());
        assertEquals(ScenarioStage.TRAFFIC_CONTROL, ScenarioEventType.REFRESH_TRAFFIC_CONTROL.stage());
        assertEquals(ScenarioStage.EMERGENCY, ScenarioEventType.SUBMIT_EMERGENCY.stage());
        assertEquals(ScenarioStage.EMERGENCY, ScenarioEventType.DECIDE_EMERGENCY.stage());
        assertEquals(ScenarioStage.RESCUE, ScenarioEventType.REFRESH_RESCUE.stage());
        assertEquals(ScenarioStage.RESCUE, ScenarioEventType.ARRIVE_RESCUE.stage());
        assertEquals(ScenarioStage.RESCUE, ScenarioEventType.RESOLVE_EMERGENCY.stage());
        assertEquals(ScenarioStage.EVALUATION, ScenarioEventType.EVALUATE.stage());
    }

    @Test
    void immutableCollections() {
        ScenarioDefinition d = def(List.of(ev("A", T0, ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC)));
        assertThrows(UnsupportedOperationException.class, () -> d.events().add(ev("X", T0, ScenarioEventType.INGEST_TRAFFIC, ScenarioStage.TRAFFIC)));
        assertThrows(UnsupportedOperationException.class, () -> d.configuration().put("k", "v"));
        assertThrows(UnsupportedOperationException.class, () -> d.assumptions().add("x"));
    }

    @Test
    void eventParametersImmutable() {
        ScenarioEvent e = new ScenarioEvent("A", ScenarioStage.TRAFFIC, ScenarioEventType.INGEST_TRAFFIC, T0, null, Map.of("k", "v"));
        assertThrows(UnsupportedOperationException.class, () -> e.parameters().put("x", "y"));
    }

    // ScenarioRun transitions
    @Test
    void runTransitionsAndTerminal() {
        ScenarioRun run = new ScenarioRun("RUN-1", "SCN", T0, Instant.parse("2026-01-01T08:00:00Z"), T0,
                Instant.parse("2026-01-01T08:00:00Z"), RunStatus.RUNNING, 0, java.util.Set.of(), List.of(), Map.of(), List.of());
        assertFalse(run.isTerminal());
        ScenarioRun advanced = run.withAdvanced(1, T0.plusMinutes(1), Instant.parse("2026-01-01T08:01:00Z"));
        assertEquals(1, advanced.nextEventIndex());
        ScenarioRun staged = advanced.withCompletedStage(ScenarioStage.TRAFFIC);
        assertTrue(staged.completedStages().contains(ScenarioStage.TRAFFIC));
        ScenarioRun completed = staged.withStatus(RunStatus.COMPLETED, T0, Instant.parse("2026-01-01T08:00:00Z"));
        assertTrue(completed.isTerminal());
        assertTrue(completed.isComplete());
        ScenarioRun incomplete = staged.withStatus(RunStatus.INCOMPLETE, T0, Instant.parse("2026-01-01T08:00:00Z"));
        assertTrue(incomplete.isTerminal());
        assertFalse(incomplete.isComplete());
        ScenarioRun aborted = staged.withStatus(RunStatus.ABORTED, T0, Instant.parse("2026-01-01T08:00:00Z"));
        assertTrue(aborted.isTerminal());
        ScenarioRun failed = staged.withFailure("boom", T0, Instant.parse("2026-01-01T08:00:00Z"));
        assertEquals(List.of("boom"), failed.failureReasons());
        ScenarioRun warned = staged.withWarning("careful");
        assertEquals(List.of("careful"), warned.warnings());
        // immutable
        assertThrows(UnsupportedOperationException.class, () -> completed.completedStages().add(ScenarioStage.TRAFFIC));
        assertThrows(UnsupportedOperationException.class, () -> completed.warnings().add("x"));
    }

    @Test
    void noDuplicateStageEntries() {
        ScenarioRun run = new ScenarioRun("RUN-1", "SCN", T0, Instant.parse("2026-01-01T08:00:00Z"), T0,
                Instant.parse("2026-01-01T08:00:00Z"), RunStatus.RUNNING, 0, java.util.Set.of(), List.of(), Map.of(), List.of());
        ScenarioRun r = run.withCompletedStage(ScenarioStage.TRAFFIC).withCompletedStage(ScenarioStage.TRAFFIC);
        assertEquals(1, r.completedStages().stream().filter(s -> s == ScenarioStage.TRAFFIC).count());
    }
}
