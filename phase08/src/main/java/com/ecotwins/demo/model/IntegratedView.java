package com.ecotwins.demo.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Fully integrated read-only dashboard snapshot. One source failure never drops
 * other sections; unavailable sections are explicit.
 *
 * @param runId            run id
 * @param scenarioId       scenario id
 * @param runStatus        run status
 * @param simulatedTime    simulated time
 * @param traffic          traffic section
 * @param emissions        emissions section
 * @param forecast         forecast section
 * @param predictedEvents  predicted events (never emergencies)
 * @param proposals        traffic-control proposals
 * @param commands         signal commands
 * @param reports          emergency reports (no sensitive content)
 * @param activeEmergencies active emergencies
 * @param urgencyOrder     urgency order
 * @param rescueCases      rescue cases
 * @param security         security status
 * @param warnings         immutable warnings
 */
public record IntegratedView(
        String runId,
        String scenarioId,
        RunStatus runStatus,
        LocalDateTime simulatedTime,
        ViewAvailability<TrafficView> traffic,
        ViewAvailability<EmissionView> emissions,
        ViewAvailability<ForecastView> forecast,
        ViewAvailability<List<PredictedEventView>> predictedEvents,
        ViewAvailability<List<ProposalView>> proposals,
        ViewAvailability<List<SignalCommandView>> commands,
        ViewAvailability<List<ReportView>> reports,
        ViewAvailability<List<ActiveEmergencyView>> activeEmergencies,
        ViewAvailability<UrgencyOrderView> urgencyOrder,
        ViewAvailability<List<RescueCaseView>> rescueCases,
        ViewAvailability<SecurityStatusView> security,
        List<String> warnings) {

    public IntegratedView {
        Objects.requireNonNull(runStatus, "runStatus must not be null");
        Objects.requireNonNull(simulatedTime, "simulatedTime must not be null");
        List<String> copy = new ArrayList<>();
        if (warnings != null) {
            copy.addAll(warnings);
        }
        warnings = Collections.unmodifiableList(copy);
    }
}
