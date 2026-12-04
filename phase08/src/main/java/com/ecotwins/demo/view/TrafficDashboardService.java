package com.ecotwins.demo.view;

import com.ecotwins.demo.audit.IntegrationAuditService;
import com.ecotwins.demo.model.EmissionView;
import com.ecotwins.demo.model.ForecastView;
import com.ecotwins.demo.model.PredictedEventView;
import com.ecotwins.demo.model.ProposalView;
import com.ecotwins.demo.model.SignalCommandView;
import com.ecotwins.demo.model.TrafficView;
import com.ecotwins.demo.model.ViewAvailability;
import com.ecotwins.demo.scenario.SourceFailureHandler;
import com.ecotwins.demo.source.ControlViewSource;
import com.ecotwins.demo.source.ForecastViewSource;
import com.ecotwins.demo.source.TwinViewSource;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Assembles traffic, emissions, forecast, Predicted Events, Proposals, commands
 * into a single section result with per-source failure isolation. No cross-section
 * mutation. No emergency/rescue types.
 */
public final class TrafficDashboardService {

    /** Traffic dashboard section result. */
    public record TrafficDashboard(
            ViewAvailability<TrafficView> traffic,
            ViewAvailability<EmissionView> emissions,
            ViewAvailability<ForecastView> forecast,
            ViewAvailability<List<PredictedEventView>> predictedEvents,
            ViewAvailability<List<ProposalView>> proposals,
            ViewAvailability<List<SignalCommandView>> commands) {
    }

    private final TwinViewSource twin;
    private final ForecastViewSource forecast;
    private final ControlViewSource control;
    private final ForecastViewBuilder forecastViewBuilder = new ForecastViewBuilder();
    private final ControlViewBuilder controlViewBuilder = new ControlViewBuilder();
    private final SourceFailureHandler sourceFailureHandler;
    private final Duration viewStaleAfter;

    public TrafficDashboardService(TwinViewSource twin, ForecastViewSource forecast, ControlViewSource control) {
        this(twin, forecast, control, null, Duration.ofMinutes(5));
    }

    public TrafficDashboardService(TwinViewSource twin, ForecastViewSource forecast, ControlViewSource control,
                                   IntegrationAuditService auditService, Duration viewStaleAfter) {
        this.twin = Objects.requireNonNull(twin, "twin must not be null");
        this.forecast = Objects.requireNonNull(forecast, "forecast must not be null");
        this.control = Objects.requireNonNull(control, "control must not be null");
        this.sourceFailureHandler = new SourceFailureHandler(auditService);
        this.viewStaleAfter = viewStaleAfter == null ? Duration.ofMinutes(5) : viewStaleAfter;
    }

    public TrafficDashboard snapshot(LocalDateTime simulatedNow) {
        return snapshot(simulatedNow, null);
    }

    public TrafficDashboard snapshot(LocalDateTime simulatedNow, String runId) {
        ViewAvailability<TrafficView> traffic;
        try {
            traffic = AvailabilityMapper.applyStaleness(twin.trafficView(simulatedNow), simulatedNow, viewStaleAfter);
        } catch (RuntimeException e) {
            traffic = sourceFailureHandler.failed("traffic", e, simulatedNow);
        }

        ViewAvailability<EmissionView> emissions;
        try {
            emissions = AvailabilityMapper.applyStaleness(twin.emissionView(simulatedNow), simulatedNow, viewStaleAfter);
        } catch (RuntimeException e) {
            emissions = sourceFailureHandler.failed("emissions", e, simulatedNow);
        }

        ViewAvailability<ForecastView> forecastV;
        try {
            forecastV = AvailabilityMapper.applyStaleness(forecast.forecastView(simulatedNow), simulatedNow, viewStaleAfter);
        } catch (RuntimeException e) {
            forecastV = sourceFailureHandler.failed("forecast", e, simulatedNow);
        }

        ViewAvailability<List<PredictedEventView>> predicted;
        try {
            predicted = ViewAvailability.available(forecastViewBuilder.orderEvents(forecast.activePredictedEvents()), simulatedNow);
        } catch (RuntimeException e) {
            predicted = sourceFailureHandler.failed("predictedEvents", e, simulatedNow);
        }

        ViewAvailability<List<ProposalView>> proposals;
        try {
            proposals = ViewAvailability.available(controlViewBuilder.orderProposals(control.proposals()), simulatedNow);
        } catch (RuntimeException e) {
            proposals = sourceFailureHandler.failed("proposals", e, simulatedNow);
        }

        ViewAvailability<List<SignalCommandView>> commands;
        try {
            commands = ViewAvailability.available(controlViewBuilder.orderCommands(control.commands()), simulatedNow);
        } catch (RuntimeException e) {
            commands = sourceFailureHandler.failed("commands", e, simulatedNow);
        }

        return new TrafficDashboard(traffic, emissions, forecastV, predicted, proposals, commands);
    }
}
