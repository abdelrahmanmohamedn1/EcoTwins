package com.ecotwins.demo.support;

import com.ecotwins.demo.audit.AuditCategory;
import com.ecotwins.demo.audit.IntegrationAuditEvent;
import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.evaluation.EvaluationMetricValue;
import com.ecotwins.demo.evaluation.ImprovementDirection;
import com.ecotwins.demo.evaluation.EvaluationConclusion;
import com.ecotwins.demo.evaluation.EvaluationReport;
import com.ecotwins.demo.model.*;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Deterministic Phase-08 test fixtures. Does not import prior-phase packages. */
public final class DemoTestFixtures {

    public static final LocalDateTime SIMULATED = LocalDateTime.of(2026, 1, 1, 8, 0);
    public static final Instant REAL = Instant.parse("2026-01-01T08:00:00Z");
    public static final String RUN_ID = "RUN-SCN-TEST-00000000-0000-0000-0000-000000000000";

    public static SegmentTrafficView segment(String id) {
        return new SegmentTrafficView(id, 10, 40.0, 5.0, "FREE_FLOW", false, false, "READING-" + id,
                DataAvailability.AVAILABLE, null);
    }

    public static TrafficView trafficView(LocalDateTime at) {
        SegmentTrafficView s = segment("SEG-1");
        return new TrafficView(at, 10, 40.0, 5.0, Map.of("SEG-1", s), true, DemoDefaults.SIMULATED_LABEL);
    }

    public static EmissionView emissionView(LocalDateTime at) {
        return new EmissionView(at, 1200.0, Duration.ofMinutes(3), Map.of("CAR", 1200.0), Map.of(), true,
                DemoDefaults.ESTIMATE_LABEL);
    }

    public static ForecastView forecastView(LocalDateTime start) {
        return new ForecastView("FC-1", start, start.plus(DemoDefaults.DEFAULT_FORECAST_HORIZON), "MEDIUM", "ACTIVE",
                List.of(), true, DemoDefaults.SIMULATED_LABEL);
    }

    public static PredictedEventView predictedEvent(String id, String segment, LocalDateTime onset) {
        return new PredictedEventView(id, "CONGESTION", segment, onset, onset.plusMinutes(10), "MEDIUM", "MEDIUM", "PREDICTED");
    }

    public static ProposalView proposal(String id) {
        return new ProposalView(id, 1, "SIGNAL_TIMING", "PROPOSED", List.of("SEG-1"), List.of("SIG-1"),
                "reduce congestion", "lower delay", SIMULATED, SIMULATED.plusMinutes(30), null, null,
                DemoDefaults.BASELINE_PLAN_ID, Map.of("signal_delay_seconds", 10.0), Map.of("signal_delay_seconds", 8.0), true);
    }

    public static SignalCommandView command(String id, String verification, String application) {
        return new SignalCommandView(id, "SIG-1", "EXTEND_GREEN", "ADMIN-DECISION-1", REAL, verification, application, null);
    }

    public static ReportView report(String id) {
        return new ReportView(id, "SENDER-1", "INSTITUTIONAL", "SEG-1", "HIGH", "ACCEPTED", SIMULATED, null, null);
    }

    public static ActiveEmergencyView activeEmergency(String id) {
        return new ActiveEmergencyView(id, "REPORT-1", "SEG-1", "HIGH", SIMULATED, "ACTIVE");
    }

    public static RescueCaseView rescueCase(String id, String state) {
        return new RescueCaseView(id, "REPORT-1", "SEG-1", "HIGH", state, "ROUTE-1", List.of("SEG-1"),
                Duration.ofMinutes(4), SIMULATED.plusMinutes(4), List.of(), null, null, null, null, null);
    }

    public static UrgencyOrderView urgencyOrder(LocalDateTime at) {
        return new UrgencyOrderView(at, List.of(new UrgencyEntryView(1, "AE-1", "HIGH", Duration.ofMinutes(4),
                Duration.ofMinutes(1), "severity first")), DataAvailability.AVAILABLE, null);
    }

    public static SecurityEventView securityEvent(String id, SecurityEventType type, VerificationOutcome outcome) {
        return new SecurityEventView(id, type, REAL, SIMULATED, "ACTOR-1", "SUBJECT-1", outcome, null, false);
    }

    public static ScenarioRun scenarioRun(String runId, String scenarioId, RunStatus status) {
        return new ScenarioRun(runId, scenarioId, SIMULATED, REAL, SIMULATED, REAL, status, 0,
                java.util.Set.of(ScenarioStage.SETUP), List.of(), Map.of(), List.of());
    }

    public static ScenarioEvent scenarioEvent(String id, ScenarioStage stage, ScenarioEventType type, LocalDateTime at) {
        return new ScenarioEvent(id, stage, type, at, null, Map.of());
    }

    public static EvaluationMetricValue metric(String key, double value, ImprovementDirection direction) {
        return new EvaluationMetricValue(key, key, "unit", value, "test", direction);
    }

    public static IntegrationAuditEvent auditEvent(String eventId, String runId, AuditCategory category, String action) {
        return new IntegrationAuditEvent(eventId, runId, category, SIMULATED, REAL, "test", action, null, "OK", null, null);
    }

    public static EvaluationReport evaluationReport(String reportId, String runId) {
        return new EvaluationReport(reportId, runId, "SCN-TEST", DemoDefaults.BASELINE_PLAN_ID, SIMULATED,
                SIMULATED.plusHours(1), List.of(), EvaluationConclusion.NO_IMPROVEMENT, List.of(), List.of(),
                "v1", true, REAL);
    }

    public static LocalDateTime simulated() { return SIMULATED; }
    public static Instant real() { return REAL; }

    private DemoTestFixtures() {
    }
}
