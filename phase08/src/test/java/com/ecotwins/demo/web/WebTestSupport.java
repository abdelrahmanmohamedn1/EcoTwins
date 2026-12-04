package com.ecotwins.demo.web;

import com.ecotwins.demo.audit.InMemoryIntegrationAuditPort;
import com.ecotwins.demo.evaluation.*;
import com.ecotwins.demo.scenario.*;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.source.*;

import java.nio.file.Path;

/** Shared wiring for web tests. */
final class WebTestSupport {

    static DemoHttpServer server(int port) {
        StandardScenarioCatalog catalog = new StandardScenarioCatalog();
        InMemoryScenarioRunStore store = new InMemoryScenarioRunStore();
        InMemoryIntegrationAuditPort audit = new InMemoryIntegrationAuditPort();
        ScenarioRunService runService = new ScenarioRunService(store, catalog, audit);
        ScenarioActionPort actionPort = (def, ev, s, r) -> { }; // no-op fake for web tests
        EndToEndScenarioService e2e = new EndToEndScenarioService(runService, actionPort);
        IntegrationViewService viewService = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(),
                new InMemorySecurityViewSource(), null);
        ScenarioFacade scenarioFacade = new ScenarioFacade(runService, catalog, e2e, actionPort, viewService);
        EvaluationReportStore evalStore = new InMemoryEvaluationReportStore();
        EvaluationService evalService = new EvaluationService(evalStore, catalog, audit);
        EvaluationFacade evalFacade = new EvaluationFacade(evalService, evalStore);
        Path html = DemoServerLauncher.resolveDashboardAsset("ecotwins-dashboard.html");
        Path js = DemoServerLauncher.resolveDashboardAsset("ecotwins-dashboard.js");
        return new DemoHttpServer(port, scenarioFacade, evalFacade, audit, html, js);
    }

    private WebTestSupport() {
    }
}
