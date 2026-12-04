package com.ecotwins.demo.snapshot;

import com.ecotwins.demo.config.DemoConfiguration;
import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.model.IntegratedView;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.model.SecurityStatusView;
import com.ecotwins.demo.model.ViewAvailability;
import com.ecotwins.demo.scenario.SourceFailureHandler;
import com.ecotwins.demo.security.SecurityDashboardService;
import com.ecotwins.demo.source.ControlViewSource;
import com.ecotwins.demo.source.EmergencyViewSource;
import com.ecotwins.demo.source.ForecastViewSource;
import com.ecotwins.demo.source.RescueViewSource;
import com.ecotwins.demo.source.SecurityViewSource;
import com.ecotwins.demo.source.TwinViewSource;
import com.ecotwins.demo.view.EmergencyDashboardService;
import com.ecotwins.demo.view.TrafficDashboardService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Reads every source, catches source failures into {@link ViewAvailability#failed},
 * marks data older than {@link DemoDefaults#VIEW_STALE_AFTER} stale, never lets one
 * source failure drop other sections, preserves run warnings + source warnings.
 * Run-aware: includes run id, scenario id, run status, warnings. No stage result is
 * invented when a source is empty.
 */
public final class IntegrationViewService {

    private final TwinViewSource twin;
    private final ForecastViewSource forecast;
    private final ControlViewSource control;
    private final EmergencyViewSource emergency;
    private final RescueViewSource rescue;
    private final SecurityViewSource security;
    private final DemoConfiguration configuration;

    private final TrafficDashboardService trafficDashboard;
    private final EmergencyDashboardService emergencyDashboard;
    private final SecurityDashboardService securityDashboard;
    private final SourceFailureHandler sourceFailureHandler;

    public IntegrationViewService(TwinViewSource twin, ForecastViewSource forecast, ControlViewSource control,
                                  EmergencyViewSource emergency, RescueViewSource rescue, SecurityViewSource security,
                                  DemoConfiguration configuration) {
        this.twin = Objects.requireNonNull(twin, "twin must not be null");
        this.forecast = Objects.requireNonNull(forecast, "forecast must not be null");
        this.control = Objects.requireNonNull(control, "control must not be null");
        this.emergency = Objects.requireNonNull(emergency, "emergency must not be null");
        this.rescue = Objects.requireNonNull(rescue, "rescue must not be null");
        this.security = Objects.requireNonNull(security, "security must not be null");
        this.configuration = configuration == null ? DemoConfiguration.defaults() : configuration;

        this.trafficDashboard = new TrafficDashboardService(twin, forecast, control, null, this.configuration.viewStaleAfter());
        this.emergencyDashboard = new EmergencyDashboardService(emergency, rescue);
        this.securityDashboard = new SecurityDashboardService(security);
        this.sourceFailureHandler = new SourceFailureHandler();
    }

    /** Integrated snapshot for a run at a caller-supplied simulated time. */
    public IntegratedView snapshot(ScenarioRun run, LocalDateTime simulatedNow) {
        Objects.requireNonNull(run, "run must not be null");
        Objects.requireNonNull(simulatedNow, "simulatedNow must not be null");

        List<String> warnings = new ArrayList<>(run.warnings());
        warnings.addAll(run.failureReasons());

        var traffic = trafficDashboard.snapshot(simulatedNow, run.runId());
        var emergencies = emergencyDashboard.snapshot(simulatedNow);

        ViewAvailability<SecurityStatusView> securityView;
        try {
            securityView = ViewAvailability.available(securityDashboard.snapshot(simulatedNow), simulatedNow);
        } catch (RuntimeException e) {
            securityView = sourceFailureHandler.failed("security", e, simulatedNow);
        }

        // collect source warnings honestly
        collectWarnings(warnings, traffic.traffic(), "traffic");
        collectWarnings(warnings, traffic.emissions(), "emissions");
        collectWarnings(warnings, traffic.forecast(), "forecast");
        collectWarnings(warnings, traffic.predictedEvents(), "predictedEvents");
        collectWarnings(warnings, traffic.proposals(), "proposals");
        collectWarnings(warnings, traffic.commands(), "commands");
        collectWarnings(warnings, emergencies.reports(), "reports");
        collectWarnings(warnings, emergencies.activeEmergencies(), "activeEmergencies");
        collectWarnings(warnings, emergencies.urgencyOrder(), "urgencyOrder");
        collectWarnings(warnings, emergencies.rescueCases(), "rescueCases");
        collectWarnings(warnings, securityView, "security");

        return new IntegratedView(
                run.runId(),
                run.scenarioId(),
                run.status(),
                simulatedNow,
                traffic.traffic(),
                traffic.emissions(),
                traffic.forecast(),
                traffic.predictedEvents(),
                traffic.proposals(),
                traffic.commands(),
                emergencies.reports(),
                emergencies.activeEmergencies(),
                emergencies.urgencyOrder(),
                emergencies.rescueCases(),
                securityView,
                dedup(warnings));
    }

    private static <T> void collectWarnings(List<String> warnings, ViewAvailability<T> v, String section) {
        if (v != null && !v.isAvailable() && v.reason() != null) {
            warnings.add(section + ": " + v.availability() + " - " + v.reason());
        }
    }

    private static List<String> dedup(List<String> in) {
        List<String> out = new ArrayList<>();
        for (String s : in) {
            if (s != null && !out.contains(s)) {
                out.add(s);
            }
        }
        return out;
    }
}
