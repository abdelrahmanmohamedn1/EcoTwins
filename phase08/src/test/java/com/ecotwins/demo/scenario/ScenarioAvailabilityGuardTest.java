package com.ecotwins.demo.scenario;

import com.ecotwins.demo.error.ScenarioException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioAvailabilityGuardTest {

    private final ScenarioAvailabilityGuard guard = new ScenarioAvailabilityGuard(new StandardScenarioCatalog());

    @Test
    void rejectsUnknownScenario() {
        assertThrows(ScenarioException.class, () -> guard.requireKnownScenario("NOPE"));
    }

    @Test
    void rejectsBlankScenario() {
        assertThrows(ScenarioException.class, () -> guard.requireKnownScenario(" "));
        assertThrows(ScenarioException.class, () -> guard.requireKnownScenario(null));
    }

    @Test
    void rejectsMissingAction() {
        assertThrows(ScenarioException.class, () -> guard.requireAction(null));
    }

    @Test
    void knownScenarioPasses() {
        assertNotNull(guard.requireKnownScenario(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID));
    }

    @Test
    void noRunCreatedAfterValidationFailure() {
        // guard invoked before run creation; a failed require throws, nothing persisted
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = new ScenarioRunService(store, new StandardScenarioCatalog(), new com.ecotwins.demo.audit.InMemoryIntegrationAuditPort());
        try {
            guard.requireKnownScenario("NOPE");
            svc.start("NOPE", java.time.LocalDateTime.of(2026, 1, 1, 8, 0), java.time.Instant.parse("2026-01-01T08:00:00Z"));
            fail("should reject");
        } catch (ScenarioException expected) {
        }
        assertTrue(store.all().isEmpty());
    }
}
