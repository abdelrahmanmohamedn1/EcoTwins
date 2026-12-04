package com.ecotwins.demo.scenario;

import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioEvent;
import com.ecotwins.demo.model.ScenarioRun;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Optional callback invoked for an {@code EVALUATE} event (T129). Failure is
 * recorded as an explicit unavailable evaluation result, never fabricated.
 */
@FunctionalInterface
public interface EvaluationCallback {

    void evaluate(ScenarioDefinition definition, ScenarioEvent event, ScenarioRun run, LocalDateTime simulatedNow, Instant realNow);
}
