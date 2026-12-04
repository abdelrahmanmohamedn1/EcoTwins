package com.ecotwins.demo.view;

import com.ecotwins.demo.audit.IntegrationAuditService;
import com.ecotwins.demo.model.ActiveEmergencyView;
import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.ReportView;
import com.ecotwins.demo.model.RescueCaseView;
import com.ecotwins.demo.model.UrgencyOrderView;
import com.ecotwins.demo.model.ViewAvailability;
import com.ecotwins.demo.scenario.SourceFailureHandler;
import com.ecotwins.demo.source.EmergencyViewSource;
import com.ecotwins.demo.source.RescueViewSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Assembles reports, Active Emergencies, Urgency Order, rescue cases with
 * per-source failure isolation and redaction. No forecast/control/crypto types.
 */
public final class EmergencyDashboardService {

    public record EmergencyDashboard(
            ViewAvailability<List<ReportView>> reports,
            ViewAvailability<List<ActiveEmergencyView>> activeEmergencies,
            ViewAvailability<UrgencyOrderView> urgencyOrder,
            ViewAvailability<List<RescueCaseView>> rescueCases) {
    }

    private final EmergencyViewSource emergency;
    private final RescueViewSource rescue;
    private final EmergencyViewBuilder emergencyViewBuilder = new EmergencyViewBuilder();
    private final UrgencyOrderViewBuilder urgencyOrderViewBuilder = new UrgencyOrderViewBuilder();
    private final RescueViewBuilder rescueViewBuilder = new RescueViewBuilder();
    private final SourceFailureHandler sourceFailureHandler;

    public EmergencyDashboardService(EmergencyViewSource emergency, RescueViewSource rescue) {
        this(emergency, rescue, null);
    }

    public EmergencyDashboardService(EmergencyViewSource emergency, RescueViewSource rescue, IntegrationAuditService auditService) {
        this.emergency = Objects.requireNonNull(emergency, "emergency must not be null");
        this.rescue = Objects.requireNonNull(rescue, "rescue must not be null");
        this.sourceFailureHandler = new SourceFailureHandler(auditService);
    }

    public EmergencyDashboard snapshot(LocalDateTime simulatedNow) {
        ViewAvailability<List<ReportView>> reports;
        try {
            reports = ViewAvailability.available(emergencyViewBuilder.orderReports(emergency.reports()), simulatedNow);
        } catch (RuntimeException e) {
            reports = sourceFailureHandler.failed("reports", e, simulatedNow);
        }

        ViewAvailability<List<ActiveEmergencyView>> activeEmergencies;
        try {
            activeEmergencies = ViewAvailability.available(emergencyViewBuilder.orderEmergencies(emergency.activeEmergencies()), simulatedNow);
        } catch (RuntimeException e) {
            activeEmergencies = sourceFailureHandler.failed("activeEmergencies", e, simulatedNow);
        }

        ViewAvailability<UrgencyOrderView> urgencyOrder;
        try {
            Optional<UrgencyOrderView> order = rescue.urgencyOrder();
            if (order.isPresent()) {
                urgencyOrder = ViewAvailability.available(urgencyOrderViewBuilder.build(order.get().generatedAt(), order.get().entries()), simulatedNow);
            } else {
                urgencyOrder = ViewAvailability.available(urgencyOrderViewBuilder.empty(simulatedNow), simulatedNow);
            }
        } catch (RuntimeException e) {
            urgencyOrder = sourceFailureHandler.failed("urgencyOrder", e, simulatedNow);
        }

        ViewAvailability<List<RescueCaseView>> rescueCases;
        try {
            rescueCases = ViewAvailability.available(rescueViewBuilder.order(rescue.rescueCases()), simulatedNow);
        } catch (RuntimeException e) {
            rescueCases = sourceFailureHandler.failed("rescueCases", e, simulatedNow);
        }

        return new EmergencyDashboard(reports, activeEmergencies, urgencyOrder, rescueCases);
    }
}
