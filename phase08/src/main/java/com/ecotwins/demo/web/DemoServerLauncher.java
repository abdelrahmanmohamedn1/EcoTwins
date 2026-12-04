package com.ecotwins.demo.web;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.audit.IntegrationAuditPort;
import com.ecotwins.demo.config.DemoConfiguration;
import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.evaluation.EvaluationFacade;
import com.ecotwins.demo.evaluation.EvaluationReportStore;
import com.ecotwins.demo.evaluation.InMemoryEvaluationReportStore;
import com.ecotwins.demo.evaluation.EvaluationService;
import com.ecotwins.demo.integration.CompositeSecurityViewSource;
import com.ecotwins.demo.integration.PriorPhaseScenarioActionAdapter;
import com.ecotwins.demo.scenario.EndToEndScenarioService;
import com.ecotwins.demo.scenario.InMemoryScenarioRunStore;
import com.ecotwins.demo.scenario.ScenarioActionPort;
import com.ecotwins.demo.scenario.ScenarioFacade;
import com.ecotwins.demo.scenario.ScenarioRunService;
import com.ecotwins.demo.scenario.StandardScenarioCatalog;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.InMemoryControlViewSource;
import com.ecotwins.demo.source.InMemoryEmergencyViewSource;
import com.ecotwins.demo.source.InMemoryForecastViewSource;
import com.ecotwins.demo.source.InMemoryRescueViewSource;
import com.ecotwins.demo.source.InMemorySecurityViewSource;
import com.ecotwins.demo.source.InMemoryTwinViewSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Wires configuration, {@link StandardScenarioCatalog}, in-memory stores,
 * prior-phase adapters, {@link PriorPhaseScenarioActionAdapter},
 * {@code DemoFixtureFactory}, {@link DemoHttpServer} and a demo run on
 * {@link DemoDefaults#HTTP_PORT}. Launch from repository root after
 * {@code mvn -q -DskipTests package}:
 * {@code java -cp phase08/target/classes:phase02/target/classes:... com.ecotwins.demo.web.DemoServerLauncher}
 * (exact classpath in phase08/docs/integration-dashboard-evaluation.md).
 * Static dashboard assets are resolved from {@code phase08/Front-end/integration}
 * or {@code Front-end/integration} relative to the working directory.
 */
public final class DemoServerLauncher {

    public static void main(String[] args) throws Exception {
        DemoHttpServer server = build(DemoDefaults.HTTP_PORT);
        server.start();
        System.out.println("EcoTwins Phase 08 dashboard listening on http://localhost:" + server.port());
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
    }

    /** Build a fully wired server (no start). */
    public static DemoHttpServer build(int port) {
        DemoConfiguration configuration = new DemoConfiguration(
                DemoDefaults.BASELINE_PLAN_ID, DemoDefaults.VIEW_STALE_AFTER,
                DemoDefaults.EVALUATION_MAX_DURATION, port);

        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore runStore = new InMemoryScenarioRunStore();
        IntegrationAuditPort auditPort = new InMemoryIntegrationAuditPort();

        ScenarioRunService runService = new ScenarioRunService(runStore, catalog, auditPort);
        ScenarioActionPort actionPort = new PriorPhaseScenarioActionAdapter(); // prior phases 03-07 not wired (documented)
        EndToEndScenarioService endToEnd = new EndToEndScenarioService(runService, actionPort);

        // in-memory sources; prior-phase adapters would populate these in a full build (documented)
        InMemoryTwinViewSource twin = new InMemoryTwinViewSource();
        InMemoryForecastViewSource forecast = new InMemoryForecastViewSource();
        InMemoryControlViewSource control = new InMemoryControlViewSource();
        InMemoryEmergencyViewSource emergency = new InMemoryEmergencyViewSource();
        InMemoryRescueViewSource rescue = new InMemoryRescueViewSource();
        InMemorySecurityViewSource security = new InMemorySecurityViewSource();

        IntegrationViewService viewService = new IntegrationViewService(twin, forecast, control, emergency, rescue,
                new CompositeSecurityViewSource(List.of(security)), configuration);

        ScenarioFacade scenarioFacade = new ScenarioFacade(runService, catalog, endToEnd, actionPort, viewService);

        EvaluationReportStore evaluationStore = new InMemoryEvaluationReportStore();
        EvaluationService evaluationService = new EvaluationService(evaluationStore, catalog, auditPort);
        EvaluationFacade evaluationFacade = new EvaluationFacade(evaluationService, evaluationStore);

        // a demo run on the default scenario (start only; Phase 03-07 actions are not wired, documented)
        try {
            scenarioFacade.start(DemoDefaults.DEFAULT_SCENARIO_ID,
                    java.time.LocalDateTime.of(2026, 1, 1, 8, 0), java.time.Instant.parse("2026-01-01T08:00:00Z"));
        } catch (RuntimeException ignored) {
            // demo run is best-effort; server still starts
        }

        Path html = resolveDashboardAsset("ecotwins-dashboard.html");
        Path js = resolveDashboardAsset("ecotwins-dashboard.js");

        return new DemoHttpServer(port, scenarioFacade, evaluationFacade, auditPort, html, js);
    }

    /**
     * Resolve a dashboard asset under {@code phase08/Front-end/integration} or {@code Front-end/integration}
     * relative to the working directory (repo root, module dir, or module parent); falls back to the
     * {@code phase08/Front-end/integration} location for {@link DemoHttpServer}'s built-in fallback page.
     */
    static Path resolveDashboardAsset(String name) {
        List<Path> candidates = List.of(
                Path.of("phase08", "Front-end", "integration", name),
                Path.of("Front-end", "integration", name),
                Path.of("..", "phase08", "Front-end", "integration", name),
                Path.of("..", "Front-end", "integration", name));
        for (Path c : candidates) {
            if (Files.exists(c)) {
                return c;
            }
        }
        return Path.of("phase08", "Front-end", "integration", name);
    }
}
