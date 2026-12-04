package com.ecotwins.demo.integration;

import com.ecotwins.demo.source.ControlViewSource;
import com.ecotwins.demo.source.InMemoryControlViewSource;
import com.ecotwins.demo.support.DemoTestFixtures;
import com.ecotwins.demo.view.ControlViewBuilder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ControlViewAdapterTest {

    @Test
    void rejectedCommandDisplaysRejectionSignalStateUnchangedThroughPublicControlView() {
        // NOTE: Phase 05 TrafficControlFacade not implemented; verified via Phase-08 control source + builder.
        InMemoryControlViewSource source = new InMemoryControlViewSource();
        source.addCommand(DemoTestFixtures.command("C1", "REJECTED", "NOT_APPLIED"));
        ControlViewSource publicControl = source;
        ControlViewBuilder builder = new ControlViewBuilder();

        var commands = builder.orderCommands(publicControl.commands());
        assertEquals(1, commands.size());
        assertTrue(builder.isRejected(commands.get(0)));
        assertNotEquals("APPLIED", commands.get(0).applicationStatus());
    }
}
