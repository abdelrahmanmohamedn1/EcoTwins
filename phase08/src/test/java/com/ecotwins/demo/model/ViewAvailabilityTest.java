package com.ecotwins.demo.model;

import com.ecotwins.demo.error.DemoException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ViewAvailabilityTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void availableFactory() {
        ViewAvailability<String> v = ViewAvailability.available("x", T);
        assertTrue(v.isAvailable());
        assertEquals(DataAvailability.AVAILABLE, v.availability());
        assertEquals("x", v.value());
        assertNull(v.reason());
        assertEquals("x", v.requireValue());
        assertEquals(T, v.simulatedAt());
    }

    @Test
    void availableRejectsNullValueAndReason() {
        assertThrows(IllegalArgumentException.class, () -> ViewAvailability.available(null, T));
        assertThrows(IllegalArgumentException.class, () -> new ViewAvailability<>(DataAvailability.AVAILABLE, "x", "r", T));
    }

    @Test
    void nonAvailableRejectsValueAndBlankReason() {
        assertThrows(IllegalArgumentException.class, () -> new ViewAvailability<>(DataAvailability.UNAVAILABLE, "x", "r", T));
        assertThrows(IllegalArgumentException.class, () -> ViewAvailability.unavailable("", T));
        assertThrows(IllegalArgumentException.class, () -> ViewAvailability.unavailable(" ", T));
        assertThrows(IllegalArgumentException.class, () -> ViewAvailability.failed(null, T));
    }

    @Test
    void nonAvailableStates() {
        assertEquals(DataAvailability.STALE, ViewAvailability.stale("old", T).availability());
        assertEquals(DataAvailability.UNAVAILABLE, ViewAvailability.unavailable("none", T).availability());
        assertEquals(DataAvailability.INVALID, ViewAvailability.invalid("bad", T).availability());
        assertEquals(DataAvailability.FAILED, ViewAvailability.failed("err", T).availability());
        assertNull(ViewAvailability.stale("old", T).value());
        assertFalse(ViewAvailability.stale("old", T).isAvailable());
    }

    @Test
    void requireValueThrowsWhenNotAvailable() {
        ViewAvailability<String> v = ViewAvailability.failed("err", T);
        assertThrows(DemoException.class, v::requireValue);
    }

    @Test
    void nullSimulatedAtRejected() {
        assertThrows(NullPointerException.class, () -> ViewAvailability.available("x", null));
    }
}
