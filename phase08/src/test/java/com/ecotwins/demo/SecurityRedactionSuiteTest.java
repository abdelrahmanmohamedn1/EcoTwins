package com.ecotwins.demo;

import com.ecotwins.demo.audit.*;
import com.ecotwins.demo.evaluation.*;
import com.ecotwins.demo.model.*;
import com.ecotwins.demo.scenario.*;
import com.ecotwins.demo.security.*;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import com.ecotwins.demo.view.IntegrationViewJsonCodec;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SecurityRedactionSuiteTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    private static final java.util.Set<String> FORBIDDEN_KEYS = java.util.Set.of(
            "description", "payload", "privateKey", "signature", "ciphertext", "secret", "credential", "wrappedKey", "iv");

    @Test
    void noForbiddenFieldsInAnyJson() {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        ScenarioRunService runService = new ScenarioRunService(store, catalog, audit);
        EndToEndScenarioService e2e = new EndToEndScenarioService(runService, new FakeScenarioActionPort());
        ScenarioRun run = e2e.runToCompletion(com.ecotwins.demo.config.DemoDefaults.DEFAULT_SCENARIO_ID, T, R);

        IntegrationViewService viewService = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(), new InMemorySecurityViewSource(), null);
        String viewJson = new IntegrationViewJsonCodec().encode(viewService.snapshot(run, T.plusMinutes(100)));

        String auditJson = new AuditTraceJsonCodec().encode(new RunTraceService().build(run.runId(), audit));

        EvaluationService evalService = new EvaluationService(new InMemoryEvaluationReportStore(), catalog, audit);
        LocalDateTime to = T.plusHours(1);
        EvaluationReport report = evalService.evaluate(run, T, to, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), to, R);
        String evalJson = new EvaluationReportJsonCodec().encode(report);

        for (String json : List.of(viewJson, auditJson, evalJson)) {
            String lower = json.toLowerCase();
            for (String f : FORBIDDEN_KEYS) {
                if (f.equals("iv")) {
                    assertFalse(json.contains("\"iv\""), "iv field in JSON");
                    continue;
                }
                assertFalse(lower.contains(f.toLowerCase()), "forbidden '" + f + "' in JSON");
            }
        }
    }
}
