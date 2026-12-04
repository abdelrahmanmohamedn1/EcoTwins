package com.ecotwins.demo.scenario;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.ViewAvailability;
import com.ecotwins.demo.scenario.SourceFailureHandler;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioSourceFailureTest {

    @Test
    void sourceFailureRecordedNotShownAsCurrent() {
        SourceFailureHandler h = new SourceFailureHandler();
        ViewAvailability<String> v = h.failed("traffic", new RuntimeException("boom"), LocalDateTime.of(2026, 1, 1, 8, 0));
        assertEquals(DataAvailability.FAILED, v.availability());
        assertNull(v.value());
        assertFalse(v.reason().isBlank());
    }
}
