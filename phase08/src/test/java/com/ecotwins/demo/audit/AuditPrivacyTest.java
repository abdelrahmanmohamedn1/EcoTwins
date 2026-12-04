package com.ecotwins.demo.audit;

import com.ecotwins.demo.scenario.*;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AuditPrivacyTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    private static final java.util.Set<String> FORBIDDEN = java.util.Set.of(
            "description", "payload", "signature", "ciphertext", "credential", "wrappedkey", "privatekey", "secret", "real-world", "real world");

    @Test
    void auditAndJsonContainNoSensitiveContent() {
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRunService svc = new ScenarioRunService(store, new StandardScenarioCatalog(), audit);
        var run = svc.start(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);
        svc.step(run.runId(), new FakeScenarioActionPort(), T.plusMinutes(1), R);
        svc.abort(run.runId(), "stop", T.plusMinutes(2), R);

        var trace = new RunTraceService().build(run.runId(), audit);
        String json = new AuditTraceJsonCodec().encode(trace).toLowerCase();
        for (String f : FORBIDDEN) {
            assertFalse(json.contains(f), "forbidden in audit JSON: " + f);
        }
        assertFalse(json.contains("\"iv\""), "no iv field");
    }
}
