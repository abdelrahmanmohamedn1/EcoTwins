package com.ecotwins.demo.view;

import com.ecotwins.demo.model.ProposalView;
import com.ecotwins.demo.model.SignalCommandView;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ControlViewBuilderTest {

    @Test
    void proposalLifecycleBaselineComparisonCommandVerificationNoMutation() {
        ControlViewBuilder b = new ControlViewBuilder();
        ProposalView p = DemoTestFixtures.proposal("P1");
        List<ProposalView> ordered = b.orderProposals(List.of(p));
        assertEquals("P1", ordered.get(0).proposalId());
        assertEquals(2.0, ordered.get(0).baselineMetrics().get("signal_delay_seconds") - ordered.get(0).proposedMetrics().get("signal_delay_seconds"), 1e-9);
        assertTrue(ordered.get(0).improved());
        // baseline preserved
        assertEquals(10.0, ordered.get(0).baselineMetrics().get("signal_delay_seconds"));
        assertEquals(8.0, ordered.get(0).proposedMetrics().get("signal_delay_seconds"));
    }

    @Test
    void rejectedCommandMarkedNotAppliedSignalStateUnchanged() {
        ControlViewBuilder b = new ControlViewBuilder();
        SignalCommandView rejected = DemoTestFixtures.command("C1", "REJECTED", "NOT_APPLIED");
        assertTrue(b.isRejected(rejected));
        SignalCommandView applied = DemoTestFixtures.command("C2", "PASSED", "APPLIED");
        assertFalse(b.isRejected(applied));
    }
}
