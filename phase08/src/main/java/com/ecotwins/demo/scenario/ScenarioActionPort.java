package com.ecotwins.demo.scenario;

import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioEvent;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Prior-phase action bridge. Implementations dispatch to prior-phase facades but
 * MUST NOT fabricate prior-phase results; failure surfaces as an exception which
 * the scenario service records honestly. No hard-coded prior-phase calls live in
 * the core scenario service.
 */
@FunctionalInterface
public interface ScenarioActionPort {

    void handle(ScenarioDefinition definition, ScenarioEvent event, LocalDateTime simulatedNow, Instant realNow);
}
