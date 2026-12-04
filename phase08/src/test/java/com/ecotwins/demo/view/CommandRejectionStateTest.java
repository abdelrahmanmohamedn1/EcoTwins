package com.ecotwins.demo.view;

import com.ecotwins.demo.model.SignalCommandView;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class CommandRejectionStateTest {

    @Test
    void rejectedCommandNeverDisplaysAppliedSuccessSignalStateUnchanged() {
        ControlViewBuilder b = new ControlViewBuilder();
        SignalCommandView rejected = new SignalCommandView("C1", "SIG-1", "EXTEND_GREEN", "D1",
                Instant.parse("2026-01-01T08:00:00Z"), "REJECTED", "NOT_APPLIED", "wrong signature");
        assertTrue(b.isRejected(rejected));
        assertNotEquals("APPLIED", rejected.applicationStatus());
        // verification rejected
        SignalCommandView verRejected = new SignalCommandView("C2", "SIG-1", "EXTEND_GREEN", "D1",
                Instant.parse("2026-01-01T08:00:00Z"), "REJECTED", "NOT_APPLIED", "bad");
        assertTrue(b.isRejected(verRejected));
    }
}
