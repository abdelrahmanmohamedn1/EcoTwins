package com.ecotwins.demo.scenario;

import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioEvent;
import com.ecotwins.demo.model.ScenarioEventType;
import com.ecotwins.demo.model.ScenarioStage;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Standard deterministic scenario catalog. IDs: SCN-NORMAL, SCN-CONGESTED,
 * SCN-EMERGENCY, SCN-SECURITY, SCN-EVALUATION. Uses only own ScenarioEvent
 * values and fixture-id strings (no prior-phase entities).
 */
public final class StandardScenarioCatalog implements ScenarioCatalog {

    public static final String SCN_NORMAL = "SCN-NORMAL";
    public static final String SCN_CONGESTED = "SCN-CONGESTED";
    public static final String SCN_EMERGENCY = "SCN-EMERGENCY";
    public static final String SCN_SECURITY = "SCN-SECURITY";
    public static final String SCN_EVALUATION = DemoDefaults.DEFAULT_SCENARIO_ID;

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 1, 1, 8, 0);
    private final ScenarioDefinitionValidator validator = new ScenarioDefinitionValidator();
    private final List<ScenarioDefinition> scenarios;

    public StandardScenarioCatalog() {
        scenarios = List.of(
                build(SCN_NORMAL, "Normal operation", "Baseline corridor without emergencies", false, false, false),
                build(SCN_CONGESTED, "Congested corridor", "Predicted congestion + blockage scenario", false, false, true),
                build(SCN_EMERGENCY, "Emergency", "Accepted emergency + rescue scenario", true, false, true),
                build(SCN_SECURITY, "Security rejection", "Scenario exercising a security rejection", false, true, false),
                build(SCN_EVALUATION, "Evaluation", "Full end-to-end evaluation scenario", true, true, true));
        scenarios.forEach(validator::validate);
    }

    private ScenarioDefinition build(String id, String name, String desc, boolean emergency,
                                     boolean securityRejection, boolean congested) {
        List<ScenarioEvent> events = new ArrayList<>();
        int t = 1;
        events.add(ev(id, "E-TRAFFIC", ScenarioStage.TRAFFIC, ScenarioEventType.INGEST_TRAFFIC, t++,
                "traffic-fixture-" + id, congested));
        events.add(ev(id, "E-EMISSIONS", ScenarioStage.EMISSIONS, ScenarioEventType.REFRESH_EMISSIONS, t++,
                "emissions-fixture-" + id, congested));
        events.add(ev(id, "E-FORECAST", ScenarioStage.FORECAST, ScenarioEventType.RUN_FORECAST, t++,
                null, congested));
        events.add(ev(id, "E-CONTROL", ScenarioStage.TRAFFIC_CONTROL, ScenarioEventType.REFRESH_TRAFFIC_CONTROL, t++,
                null, congested));
        if (emergency) {
            events.add(ev(id, "E-EMERGENCY-SUBMIT", ScenarioStage.EMERGENCY, ScenarioEventType.SUBMIT_EMERGENCY, t++,
                    "report-envelope-fixture-" + id, congested));
            events.add(ev(id, "E-EMERGENCY-DECIDE", ScenarioStage.EMERGENCY, ScenarioEventType.DECIDE_EMERGENCY, t++,
                    "admin-decision-fixture-" + id, congested));
            events.add(ev(id, "E-RESCUE-REFRESH", ScenarioStage.RESCUE, ScenarioEventType.REFRESH_RESCUE, t++,
                    null, congested));
            events.add(ev(id, "E-RESCUE-ARRIVE", ScenarioStage.RESCUE, ScenarioEventType.ARRIVE_RESCUE, t++,
                    null, congested));
            events.add(ev(id, "E-RESCUE-RESOLVE", ScenarioStage.RESCUE, ScenarioEventType.RESOLVE_EMERGENCY, t++,
                    null, congested));
        }
        events.add(ev(id, "E-EVALUATE", ScenarioStage.EVALUATION, ScenarioEventType.EVALUATE, t++,
                null, congested));
        events.sort(ScenarioDefinition.EVENT_ORDER);

        Map<String, String> config = new LinkedHashMap<>();
        config.put("baselinePlanId", DemoDefaults.BASELINE_PLAN_ID);
        config.put("simulatedOnly", "true");
        if (congested) {
            config.put("congestionProfile", "CONGESTED");
        }
        if (securityRejection) {
            config.put("injectSecurityRejection", "true");
        }

        List<String> assumptions = List.of(
                "Simulation-only; no real-world integration",
                "Baseline Signal Plan " + DemoDefaults.BASELINE_PLAN_ID + " without ambulance priority",
                "Simulated traffic and estimated emissions");

        return new ScenarioDefinition(id, name, desc, BASE, assumptions, config, events, emergency, securityRejection);
    }

    private ScenarioEvent ev(String id, String suffix, ScenarioStage stage, ScenarioEventType type, int minutesAfter,
                             String fixtureId, boolean congested) {
        Map<String, String> params = new LinkedHashMap<>();
        if (congested) {
            params.put("congestion", "true");
        }
        return new ScenarioEvent(id + "-" + suffix, stage, type, BASE.plusMinutes(minutesAfter), fixtureId, params);
    }

    @Override
    public List<ScenarioDefinition> all() {
        return scenarios;
    }

    @Override
    public Optional<ScenarioDefinition> find(String scenarioId) {
        return scenarios.stream().filter(s -> s.scenarioId().equals(scenarioId)).findFirst();
    }
}
