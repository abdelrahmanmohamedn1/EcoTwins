package com.ecotwins.demo.source;

import com.ecotwins.demo.model.RescueCaseView;
import com.ecotwins.demo.model.UrgencyOrderView;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Read-only rescue source (adapted from Phase 07 in integration). */
public interface RescueViewSource {

    Optional<UrgencyOrderView> urgencyOrder();

    List<RescueCaseView> rescueCases();

    LocalDateTime currentSimulatedTime();
}
