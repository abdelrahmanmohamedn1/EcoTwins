package com.ecotwins.demo.integration;

import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioEvent;
import com.ecotwins.demo.model.ScenarioEventType;
import com.ecotwins.demo.scenario.ScenarioActionPort;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * {@link ScenarioActionPort} that dispatches each scenario event to the correct
 * prior-phase facade binding. Facade calls are injected (Phase-08-owned
 * {@link PriorPhaseAction}); prior-phase entities are resolved only from supplied
 * fixtures/maps; security rejections and unavailable inputs surface explicitly;
 * no prior-phase entities are created directly; no prior-phase results are
 * fabricated. When no binding exists for an event type, throws {@link ScenarioException}.
 */
public final class PriorPhaseScenarioActionAdapter implements ScenarioActionPort {

    /** Phase-08-owned binding to a prior-phase facade call. */
    @FunctionalInterface
    public interface PriorPhaseAction {
        void invoke(ScenarioDefinition definition, ScenarioEvent event, LocalDateTime simulatedNow, Instant realNow);
    }

    /** Documented prior-phase target for each event type. */
    public static final Map<ScenarioEventType, String> FACADE_TARGETS = Map.ofEntries(
            Map.entry(ScenarioEventType.INGEST_TRAFFIC, "Phase03 DemoFeedFacade -> Phase04 TwinFacade.poll"),
            Map.entry(ScenarioEventType.REFRESH_EMISSIONS, "Phase04 TwinFacade.emissionSnapshot"),
            Map.entry(ScenarioEventType.RUN_FORECAST, "Phase05 ForecastFacade.forecast + refreshPredictedEvents"),
            Map.entry(ScenarioEventType.REFRESH_TRAFFIC_CONTROL, "Phase05 TrafficControlFacade.generateProposals"),
            Map.entry(ScenarioEventType.SUBMIT_EMERGENCY, "Phase06 EmergencyFacade.submit"),
            Map.entry(ScenarioEventType.DECIDE_EMERGENCY, "Phase06 EmergencyFacade.decideDriverReport"),
            Map.entry(ScenarioEventType.REFRESH_RESCUE, "Phase07 RescueCoordinator.refresh"),
            Map.entry(ScenarioEventType.ARRIVE_RESCUE, "Phase07 RescueCoordinator.arrive"),
            Map.entry(ScenarioEventType.RESOLVE_EMERGENCY, "Phase07 RescueCoordinator.resolve"),
            Map.entry(ScenarioEventType.EVALUATE, "Phase08 EvaluationService.evaluate (no direct prior-phase call)"));

    private final Map<ScenarioEventType, PriorPhaseAction> actions = new EnumMap<>(ScenarioEventType.class);

    public PriorPhaseScenarioActionAdapter() {
    }

    public PriorPhaseScenarioActionAdapter(Map<ScenarioEventType, PriorPhaseAction> actions) {
        if (actions != null) {
            this.actions.putAll(actions);
        }
    }

    /** Bind a facade call for an event type. */
    public PriorPhaseScenarioActionAdapter bind(ScenarioEventType type, PriorPhaseAction action) {
        actions.put(Objects.requireNonNull(type, "type must not be null"), Objects.requireNonNull(action, "action must not be null"));
        return this;
    }

    @Override
    public void handle(ScenarioDefinition definition, ScenarioEvent event, LocalDateTime simulatedNow, Instant realNow) {
        Objects.requireNonNull(definition, "definition must not be null");
        Objects.requireNonNull(event, "event must not be null");
        PriorPhaseAction action = actions.get(event.type());
        String target = FACADE_TARGETS.get(event.type());
        if (action == null) {
            // honest: missing prior-phase action; no fabricated success
            throw new ScenarioException("missing prior-phase action for " + event.type()
                    + " (target " + target + "); prior phase not wired");
        }
        // resolve fixtures only from the event; validate presence where required
        if (event.type().requiresFixture() && (event.fixtureId() == null || event.fixtureId().isBlank())) {
            throw new ScenarioException("event " + event.eventId() + " requires nonblank fixture id");
        }
        try {
            action.invoke(definition, event, simulatedNow, realNow);
        } catch (ScenarioException e) {
            throw e;
        } catch (RuntimeException e) {
            // surface security rejections + unavailable inputs explicitly
            throw new ScenarioException("prior-phase action failed for " + event.type() + ": " + e.getMessage(), e);
        }
    }

    public String targetFacade(ScenarioEventType type) {
        return FACADE_TARGETS.get(type);
    }
}
