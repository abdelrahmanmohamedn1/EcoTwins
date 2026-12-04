package com.ecotwins.demo.integration;

import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.model.EmissionView;
import com.ecotwins.demo.model.ForecastView;
import com.ecotwins.demo.model.RescueCaseView;
import com.ecotwins.demo.model.SegmentTrafficView;
import com.ecotwins.demo.model.TrafficView;
import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.security.TrustService;
import com.ecotwins.security.config.SecurityConfig;
import com.ecotwins.security.decision.AdministratorDecision;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.keys.InMemoryKeyManager;
import com.ecotwins.security.messaging.ProtectedMessage;
import com.ecotwins.security.signal.SignalCommand;
import com.ecotwins.security.audit.AuditLogger;
import com.ecotwins.security.domain.AuditRecord;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Deterministic demo fixtures. Phase-08 view fixtures + Phase-02 admin-decision,
 * signal-command and protected report-envelope fixtures built through Phase-02
 * public APIs with in-memory TEST keys. Never hard-coded production secrets.
 * (Phases 03–07 not implemented: traffic/emission/forecast/rescue fixtures are
 * Phase-08 own fixtures, never fabricated prior-phase outputs.)
 */
public final class DemoFixtureFactory {

    public static final LocalDateTime FIXED_SIMULATED = LocalDateTime.of(2026, 1, 1, 8, 0);
    public static final Instant FIXED_REAL = Instant.parse("2026-01-01T08:00:00Z");
    public static final String ADMIN_ID = "ADMIN-DEMO";
    public static final String SIGNAL_CONTROLLER_ID = "SIGNAL-CONTROLLER-DEMO";
    public static final String DEMO_FEED_ID = "DEMO-FEED";
    public static final String SEGMENT_ID = "SEG-DEMO-1";

    private static final class NullAudit implements AuditLogger {
        @Override public void record(AuditRecord record) { }
        @Override public List<AuditRecord> readAll() { return List.of(); }
    }

    /** Fresh in-memory Phase-02 trust service with generated TEST keys (no production secrets). */
    public TrustService newTrustService() {
        SecurityConfig config = SecurityConfig.defaults();
        return new TrustService(config, new InMemoryKeyManager(), new NullAudit(), SIGNAL_CONTROLLER_ID);
    }

    /** Deterministic traffic fixture. */
    public TrafficView trafficFixture() {
        SegmentTrafficView seg = new SegmentTrafficView(SEGMENT_ID, 10, 40.0, 5.0, "FREE_FLOW",
                false, false, "READING-DEMO-1", DataAvailability.AVAILABLE, null);
        return new TrafficView(FIXED_SIMULATED, 10, 40.0, 5.0, Map.of(SEGMENT_ID, seg), true, DemoDefaults.SIMULATED_LABEL);
    }

    /** Deterministic emission fixture. */
    public EmissionView emissionFixture() {
        return new EmissionView(FIXED_SIMULATED, 1200.0, Duration.ofMinutes(3),
                Map.of("CAR", 1200.0), Map.of(), true, DemoDefaults.ESTIMATE_LABEL);
    }

    /** Deterministic forecast fixture. */
    public ForecastView forecastFixture() {
        return new ForecastView("FC-DEMO-1", FIXED_SIMULATED, FIXED_SIMULATED.plus(DemoDefaults.DEFAULT_FORECAST_HORIZON),
                "MEDIUM", "ACTIVE", List.of(), true, DemoDefaults.SIMULATED_LABEL);
    }

    /** Deterministic rescue fixture (Phase-08 own; Phase-07 not implemented). */
    public RescueCaseView rescueFixture() {
        return new RescueCaseView("AE-DEMO-1", "REPORT-DEMO-1", SEGMENT_ID, "HIGH", "RESOLVED",
                "ROUTE-DEMO-1", List.of(SEGMENT_ID), Duration.ofMinutes(4), FIXED_SIMULATED.plusMinutes(4),
                List.of(), Duration.ofMinutes(5), FIXED_SIMULATED.plusMinutes(5), "RESOLVED", FIXED_SIMULATED.plusMinutes(5), null);
    }

    /** Invalid fixture, clearly labeled. */
    public RescueCaseView invalidRescueFixture() {
        return new RescueCaseView("AE-DEMO-INVALID", "REPORT-INVALID", SEGMENT_ID, "UNKNOWN", "UNREACHABLE",
                null, List.of(), null, null, List.of(), null, null, null, null, "UNREACHABLE");
    }

    /** Phase-02 signed Administrator decision fixture (test keys). */
    public AdministratorDecision adminDecisionFixture(TrustService trust, String decisionType, String subjectId) {
        ensureAdmin(trust);
        return trust.signDecision(ADMIN_ID, decisionType, subjectId, Map.of());
    }

    /** Phase-02 signed Signal Command fixture via public API (test keys). */
    public Optional<SignalCommand> signalCommandFixture(TrustService trust, String signalId, String commandType) {
        ensureAdmin(trust);
        AdministratorDecision decision = trust.signDecision(ADMIN_ID, "APPROVE_PROPOSAL", signalId, Map.of());
        return trust.issueSignalCommand(decision, signalId, commandType, Map.of());
    }

    /** Phase-02 protected report-envelope fixture via public API (test keys). */
    public ProtectedMessage reportEnvelopeFixture(TrustService trust) {
        ensureSender(trust, DEMO_FEED_ID, SenderCategory.INSTITUTIONAL_SENDER);
        ensureAdmin(trust);
        byte[] payload = ("{\"type\":\"EMERGENCY_REPORT\",\"segment\":\"" + SEGMENT_ID + "\"}")
                .getBytes(StandardCharsets.UTF_8);
        return trust.protect(DEMO_FEED_ID, ADMIN_ID, MessageType.EMERGENCY_REPORT, payload);
    }

    private void ensureAdmin(TrustService trust) {
        if (trust.registry().findBySenderId(ADMIN_ID).isEmpty()) {
            trust.register(ADMIN_ID, SenderCategory.ADMINISTRATOR);
        }
        if (trust.registry().findBySenderId(SIGNAL_CONTROLLER_ID).isEmpty()) {
            trust.register(SIGNAL_CONTROLLER_ID, SenderCategory.SIGNAL_CONTROLLER);
        }
    }

    private void ensureSender(TrustService trust, String senderId, SenderCategory category) {
        if (trust.registry().findBySenderId(senderId).isEmpty()) {
            trust.register(senderId, category);
        }
    }
}
