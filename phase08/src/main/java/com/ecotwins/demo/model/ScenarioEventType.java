package com.ecotwins.demo.model;

/**
 * Scenario event types. Each type maps to exactly one {@link ScenarioStage}
 * (see phase08/task "ScenarioEvent stage mapping").
 */
public enum ScenarioEventType {
    INGEST_TRAFFIC(ScenarioStage.TRAFFIC),
    REFRESH_EMISSIONS(ScenarioStage.EMISSIONS),
    RUN_FORECAST(ScenarioStage.FORECAST),
    REFRESH_TRAFFIC_CONTROL(ScenarioStage.TRAFFIC_CONTROL),
    SUBMIT_EMERGENCY(ScenarioStage.EMERGENCY),
    DECIDE_EMERGENCY(ScenarioStage.EMERGENCY),
    REFRESH_RESCUE(ScenarioStage.RESCUE),
    ARRIVE_RESCUE(ScenarioStage.RESCUE),
    RESOLVE_EMERGENCY(ScenarioStage.RESCUE),
    EVALUATE(ScenarioStage.EVALUATION);

    private final ScenarioStage stage;

    ScenarioEventType(ScenarioStage stage) {
        this.stage = stage;
    }

    /** Stage this event type belongs to. */
    public ScenarioStage stage() {
        return stage;
    }

    /** True when an explicit fixture id is required for this event type. */
    public boolean requiresFixture() {
        return this == SUBMIT_EMERGENCY;
    }
}
