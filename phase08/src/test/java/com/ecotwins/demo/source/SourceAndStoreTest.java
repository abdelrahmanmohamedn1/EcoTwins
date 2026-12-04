package com.ecotwins.demo.source;

import com.ecotwins.demo.error.EvaluationException;
import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.evaluation.EvaluationMetricValue;
import com.ecotwins.demo.evaluation.ImprovementDirection;
import com.ecotwins.demo.evaluation.InMemoryEvaluationReportStore;
import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.audit.IntegrationAuditEvent;
import com.ecotwins.demo.audit.AuditCategory;
import com.ecotwins.demo.evaluation.EvaluationConclusion;
import com.ecotwins.demo.evaluation.EvaluationReport;
import com.ecotwins.demo.model.*;
import com.ecotwins.demo.scenario.InMemoryScenarioRunStore;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SourceAndStoreTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void inMemoryTwinSource() {
        InMemoryTwinViewSource src = new InMemoryTwinViewSource();
        assertEquals(DataAvailability.UNAVAILABLE, src.trafficView(T).availability());
        src.setTrafficAvailable(DemoTestFixtures.trafficView(T));
        assertTrue(src.trafficView(T).isAvailable());
        src.setTrafficStale("old", T);
        assertEquals(DataAvailability.STALE, src.trafficView(T).availability());
        assertEquals(T, src.currentSimulatedTime());
    }

    @Test
    void inMemoryForecastSource() {
        InMemoryForecastViewSource src = new InMemoryForecastViewSource();
        src.setForecastAvailable(DemoTestFixtures.forecastView(T));
        assertTrue(src.forecastView(T).isAvailable());
        src.setPredictedEvents(List.of(DemoTestFixtures.predictedEvent("E1", "SEG-1", T)));
        assertEquals(1, src.activePredictedEvents().size());
    }

    @Test
    void inMemoryControlSource() {
        InMemoryControlViewSource src = new InMemoryControlViewSource();
        src.addProposal(DemoTestFixtures.proposal("P1"));
        src.addCommand(DemoTestFixtures.command("C1", "PASSED", "APPLIED"));
        assertEquals(1, src.proposals().size());
        assertEquals(1, src.commands().size());
    }

    @Test
    void inMemoryEmergencyAndRescue() {
        InMemoryEmergencyViewSource e = new InMemoryEmergencyViewSource();
        e.addReport(DemoTestFixtures.report("R1"));
        e.addActiveEmergency(DemoTestFixtures.activeEmergency("AE1"));
        assertEquals(1, e.reports().size());
        assertEquals(1, e.activeEmergencies().size());
        InMemoryRescueViewSource r = new InMemoryRescueViewSource();
        assertTrue(r.urgencyOrder().isEmpty());
        r.setUrgencyOrder(DemoTestFixtures.urgencyOrder(T));
        r.addRescueCase(DemoTestFixtures.rescueCase("AE1", "DISPATCHED"));
        assertTrue(r.urgencyOrder().isPresent());
        assertEquals(1, r.rescueCases().size());
    }

    @Test
    void inMemoryMetricSourcesReturnImmutable() {
        InMemoryBaselineMetricSource b = new InMemoryBaselineMetricSource();
        b.setBaseline(Map.of("m", new EvaluationMetricValue("m", "m", "u", 1.0, "x", ImprovementDirection.HIGHER_IS_BETTER)));
        var map = b.baselineMetrics("BASE", T, T.plusHours(1)).orElseThrow();
        assertThrows(UnsupportedOperationException.class, () -> map.put("x", null));
        InMemoryScenarioMetricSource s = new InMemoryScenarioMetricSource();
        var out = s.scenarioMetrics(DemoTestFixtures.scenarioRun("R", "S", RunStatus.COMPLETED), T, T.plusHours(1));
        assertThrows(UnsupportedOperationException.class, () -> out.put("x", null));
    }

    // run store
    @Test
    void runStoreUniqueInsertionOrderImmutableActiveRun() {
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        ScenarioRun r1 = DemoTestFixtures.scenarioRun("RUN-1", "S", RunStatus.RUNNING);
        store.save(r1);
        assertEquals(1, store.all().size());
        assertTrue(store.activeRun().isPresent());
        assertThrows(UnsupportedOperationException.class, () -> store.all().add(r1));
        // update same run allowed
        store.save(r1.withStatus(RunStatus.COMPLETED, T, Instant.parse("2026-01-01T08:00:00Z")));
        assertTrue(store.activeRun().isEmpty());
    }

    // report store conflicts
    @Test
    void reportStoreIdempotentAndConflict() {
        InMemoryEvaluationReportStore store = new InMemoryEvaluationReportStore();
        EvaluationReport r = DemoTestFixtures.evaluationReport("EVAL-1", "RUN-1");
        store.save(r);
        store.save(r); // idempotent identical
        assertEquals(1, store.all().size());
        EvaluationReport conflicting = new EvaluationReport("EVAL-1", "RUN-1", "S", "B", T, T.plusHours(1), List.of(),
                EvaluationConclusion.REGRESSION, List.of(), List.of(), "v", true, Instant.parse("2026-01-01T08:00:00Z"));
        assertThrows(EvaluationException.class, () -> store.save(conflicting));
    }

    // audit append-only
    @Test
    void auditAppendOnlyImmutable() {
        InMemoryIntegrationAuditPort port = new InMemoryIntegrationAuditPort();
        IntegrationAuditEvent ev = DemoTestFixtures.auditEvent("AUD-RUN-1-000001", "RUN-1", AuditCategory.SCENARIO, "START");
        port.record(ev);
        var all = port.readAll();
        assertEquals(1, all.size());
        assertThrows(UnsupportedOperationException.class, () -> all.add(ev));
        assertThrows(UnsupportedOperationException.class, () -> port.readAll().clear());
    }
}
