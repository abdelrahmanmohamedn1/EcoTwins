package com.ecotwins.demo.support;

import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioEvent;
import com.ecotwins.demo.model.ScenarioEventType;
import com.ecotwins.demo.model.ScenarioStage;
import com.ecotwins.demo.scenario.ScenarioActionPort;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Test-only fake action port; records handled events, stage order, configurable failures. Not used in production. */
public final class FakeScenarioActionPort implements ScenarioActionPort {

    private final List<ScenarioEvent> handled = new ArrayList<>();
    private final List<ScenarioStage> stageOrder = new ArrayList<>();
    private ScenarioEventType failOnType;
    private int failOnEventIndex = -1;
    private int calls = 0;

    @Override
    public void handle(ScenarioDefinition definition, ScenarioEvent event, LocalDateTime simulatedNow, Instant realNow) {
        int index = calls++;
        if (failOnType != null && event.type() == failOnType) {
            throw new RuntimeException("configured failure on " + failOnType);
        }
        if (index == failOnEventIndex) {
            throw new RuntimeException("configured failure at event index " + index);
        }
        handled.add(event);
        stageOrder.add(event.stage());
    }

    public void failOn(ScenarioEventType type) {
        this.failOnType = type;
    }

    public void failOnEventIndex(int index) {
        this.failOnEventIndex = index;
    }

    public List<ScenarioEvent> handledEvents() {
        return handled;
    }

    public List<ScenarioStage> stageOrder() {
        return stageOrder;
    }

    public int calls() {
        return calls;
    }
}
