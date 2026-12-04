package com.ecotwins.demo.source;

import com.ecotwins.demo.model.ProposalView;
import com.ecotwins.demo.model.SignalCommandView;

import java.time.LocalDateTime;
import java.util.List;

/** Read-only traffic-control source (adapted from Phase 05 in integration). */
public interface ControlViewSource {

    List<ProposalView> proposals();

    List<SignalCommandView> commands();

    LocalDateTime currentSimulatedTime();
}
