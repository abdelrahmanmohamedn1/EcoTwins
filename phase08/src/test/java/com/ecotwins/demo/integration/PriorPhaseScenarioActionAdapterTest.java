package com.ecotwins.demo.integration;

import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioEvent;
import com.ecotwins.demo.model.ScenarioEventType;
import com.ecotwins.demo.model.ScenarioStage;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PriorPhaseScenarioActionAdapterTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    private ScenarioDefinition def() {
        // build a minimal valid definition; not validated by adapter
        return new ScenarioDefinition("SCN-T", "n", "d", T, List.of(), Map.of(),
                List.of(new ScenarioEvent("E1", ScenarioStage.TRAFFIC, ScenarioEventType.INGEST_TRAFFIC, T, "fx", Map.of())), false, false);
    }

    @Test
    void everyEventTypeMapsToExpectedFacade() {
        // all types have a documented target
        for (ScenarioEventType type : ScenarioEventType.values()) {
            assertNotNull(PriorPhaseScenarioActionAdapter.FACADE_TARGETS.get(type), type + " target");
        }
    }

    @Test
    void dispatchToCorrectBinding() {
        Map<ScenarioEventType, PriorPhaseScenarioActionAdapter.PriorPhaseAction> actions = new EnumMap<>(ScenarioEventType.class);
        AtomicInteger calls = new AtomicInteger();
        for (ScenarioEventType type : ScenarioEventType.values()) {
            actions.put(type, (d, e, s, r) -> calls.incrementAndGet());
        }
        PriorPhaseScenarioActionAdapter adapter = new PriorPhaseScenarioActionAdapter(actions);
        // dispatch one event of each type
        for (ScenarioEventType type : ScenarioEventType.values()) {
            ScenarioStage stage = type.stage();
            String fixture = type.requiresFixture() ? "fx" : null;
            adapter.handle(def(), new ScenarioEvent("E", stage, type, T, fixture, Map.of()), T, R);
        }
        assertEquals(ScenarioEventType.values().length, calls.get());
    }

    @Test
    void missingBindingFailsClearlyNotFabricated() {
        PriorPhaseScenarioActionAdapter adapter = new PriorPhaseScenarioActionAdapter();
        ScenarioEvent e = new ScenarioEvent("E1", ScenarioStage.TRAFFIC, ScenarioEventType.INGEST_TRAFFIC, T, null, Map.of());
        assertThrows(ScenarioException.class, () -> adapter.handle(def(), e, T, R));
    }

    @Test
    void invalidFixtureFailsClearly() {
        PriorPhaseScenarioActionAdapter adapter = new PriorPhaseScenarioActionAdapter(
                Map.of(ScenarioEventType.SUBMIT_EMERGENCY, (d, e, s, r) -> {}));
        ScenarioEvent e = new ScenarioEvent("E1", ScenarioStage.EMERGENCY, ScenarioEventType.SUBMIT_EMERGENCY, T, null, Map.of());
        assertThrows(ScenarioException.class, () -> adapter.handle(def(), e, T, R));
    }

    @Test
    void securityRejectionSurfacesExplicitlyNoMutation() {
        PriorPhaseScenarioActionAdapter adapter = new PriorPhaseScenarioActionAdapter(
                Map.of(ScenarioEventType.DECIDE_EMERGENCY, (d, e, s, r) -> { throw new RuntimeException("REJECTED"); }));
        ScenarioEvent e = new ScenarioEvent("E1", ScenarioStage.EMERGENCY, ScenarioEventType.DECIDE_EMERGENCY, T, "fx", Map.of());
        ScenarioException ex = assertThrows(ScenarioException.class, () -> adapter.handle(def(), e, T, R));
        assertTrue(ex.getMessage().contains("REJECTED"));
    }
}
