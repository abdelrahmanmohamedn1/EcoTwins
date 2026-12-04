package com.ecotwins.demo.view;

import com.ecotwins.demo.model.RescueCaseView;

import java.time.Duration;

/**
 * Rescue Time exposed only when the rescue case is arrived/resolved; source
 * duration preserved exactly. No value before arrival.
 */
public final class RescueTimePresenter {

    private static final java.util.Set<String> ARRIVED_STATES = java.util.Set.of(
            "ARRIVED", "RESCUED", "RESOLVED", "COMPLETED", "ON_SCENE");

    public Duration rescueTime(RescueCaseView rescueCase) {
        if (rescueCase == null) {
            return null;
        }
        if (!isArrived(rescueCase)) {
            return null;
        }
        return rescueCase.rescueTime();
    }

    public boolean isArrived(RescueCaseView rescueCase) {
        if (rescueCase == null) {
            return false;
        }
        if (rescueCase.arrivalTime() != null) {
            return true;
        }
        String state = rescueCase.state();
        return state != null && ARRIVED_STATES.contains(state.toUpperCase(java.util.Locale.ROOT));
    }

    public boolean hasFinalRescueTime(RescueCaseView rescueCase) {
        return isArrived(rescueCase) && rescueCase.rescueTime() != null;
    }
}
