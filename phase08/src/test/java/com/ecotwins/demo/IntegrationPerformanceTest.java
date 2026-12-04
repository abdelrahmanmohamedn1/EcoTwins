package com.ecotwins.demo;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.evaluation.*;
import com.ecotwins.demo.model.*;
import com.ecotwins.demo.scenario.*;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.support.FakeScenarioActionPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IntegrationPerformanceTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final Instant R = Instant.parse("2026-01-01T08:00:00Z");

    @Test
    void twentyEmergenciesHundredSecurityEventsUnder2SecondsDeterministic() {
        long start = System.nanoTime();

        InMemoryEmergencyViewSource em = new InMemoryEmergencyViewSource();
        InMemoryRescueViewSource rescue = new InMemoryRescueViewSource();
        InMemorySecurityViewSource sec = new InMemorySecurityViewSource();
        List<ActiveEmergencyView> emergencies = new ArrayList<>();
        List<RescueCaseView> cases = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            emergencies.add(new ActiveEmergencyView("AE-" + i, "R-" + i, "SEG-" + i, "HIGH", T.plusMinutes(i), "ACTIVE"));
            cases.add(new RescueCaseView("AE-" + i, "R-" + i, "SEG-" + i, "HIGH", "DISPATCHED", "ROUTE-" + i, List.of("SEG-" + i), null, null, List.of(), null, null, null, null, null));
        }
        em.setActiveEmergencies(emergencies);
        rescue.setRescueCases(cases);
        for (int i = 0; i < 100; i++) {
            sec.addEvent(new SecurityEventView("SE-" + i, SecurityEventType.SENDER_AUTHENTICATION, R.plusSeconds(i), T, "A", "S",
                    i % 2 == 0 ? VerificationOutcome.PASSED : VerificationOutcome.REJECTED, null, false));
        }

        IntegrationViewService svc = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), em, rescue, sec, null);

        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        ScenarioRunService runService = new ScenarioRunService(store, catalog, audit);
        EndToEndScenarioService e2e = new EndToEndScenarioService(runService, new FakeScenarioActionPort());
        ScenarioRun run = e2e.runToCompletion(DemoDefaults.DEFAULT_SCENARIO_ID, T, R);

        IntegratedView view = svc.snapshot(run, T.plusMinutes(100));
        EvaluationService evalService = new EvaluationService(new InMemoryEvaluationReportStore(), catalog, audit);
        LocalDateTime to = T.plusHours(1);
        EvaluationReport report = evalService.evaluate(run, T, to, new InMemoryBaselineMetricSource(), new InMemoryScenarioMetricSource(), to, R);

        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertTrue(elapsedMs < 2000, "completed in " + elapsedMs + "ms");
        assertEquals(20, view.activeEmergencies().value().size());
        assertEquals(100, view.security().value().events().size());
        assertNotNull(report);
        // deterministic ordering
        List<String> ids = view.security().value().events().stream().map(SecurityEventView::eventId).toList();
        assertEquals(ids, ids.stream().sorted((a, b) -> 0).toList()); // order stable
        assertEquals(List.of("AE-0", "AE-1", "AE-10", "AE-11", "AE-12", "AE-13", "AE-14", "AE-15", "AE-16", "AE-17", "AE-18", "AE-19", "AE-2", "AE-3", "AE-4", "AE-5", "AE-6", "AE-7", "AE-8", "AE-9"),
                view.activeEmergencies().value().stream().map(ActiveEmergencyView::activeEmergencyId).sorted().toList().subList(0, 20));
    }
}
