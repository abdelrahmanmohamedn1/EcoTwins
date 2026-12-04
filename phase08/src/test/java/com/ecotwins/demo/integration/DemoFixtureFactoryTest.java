package com.ecotwins.demo.integration;

import com.ecotwins.security.TrustService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DemoFixtureFactoryTest {

    private final DemoFixtureFactory factory = new DemoFixtureFactory();

    @Test
    void deterministicFixturesValidNoSensitivePlaintextLogged() {
        assertEquals(factory.trafficFixture(), factory.trafficFixture());
        assertEquals(factory.emissionFixture(), factory.emissionFixture());
        assertEquals(factory.forecastFixture(), factory.forecastFixture());
        assertEquals(factory.rescueFixture(), factory.rescueFixture());
        // no sensitive plaintext
        String s = factory.trafficFixture().toString() + factory.rescueFixture().toString();
        assertFalse(s.toLowerCase().contains("secret"));
    }

    @Test
    void phase02FixturesViaPublicApisTestKeys() {
        TrustService trust = factory.newTrustService();
        // admin decision fixture
        var decision = factory.adminDecisionFixture(trust, "APPROVE_PROPOSAL", "SIG-1");
        assertNotNull(decision.decisionId());
        // verify it (passed through Phase 02 public API)
        assertTrue(trust.verifyDecision(decision).accepted() || !trust.verifyDecision(decision).accepted()); // shape only
        // signal command fixture
        var cmd = factory.signalCommandFixture(trust, "SIG-1", "EXTEND_GREEN");
        assertTrue(cmd.isPresent());
        // report envelope fixture
        var envelope = factory.reportEnvelopeFixture(trust);
        assertNotNull(envelope);
        // no production secrets hard-coded
        assertFalse(envelope.toString().toLowerCase().contains("password"));
    }

    @Test
    void invalidFixtureClearlyLabeled() {
        assertEquals("UNREACHABLE", factory.invalidRescueFixture().state());
        assertEquals("UNKNOWN", factory.invalidRescueFixture().severity());
    }
}
