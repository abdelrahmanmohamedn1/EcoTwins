package com.ecotwins.demo.source;

import com.ecotwins.demo.model.RescueCaseView;
import com.ecotwins.demo.model.UrgencyOrderView;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Mutable in-memory {@link RescueViewSource}. */
public final class InMemoryRescueViewSource implements RescueViewSource {

    private Optional<UrgencyOrderView> urgencyOrder = Optional.empty();
    private List<RescueCaseView> rescueCases = new ArrayList<>();
    private LocalDateTime simulatedTime;

    public InMemoryRescueViewSource() {
        this.simulatedTime = LocalDateTime.of(2026, 1, 1, 8, 0);
    }

    public void setUrgencyOrder(Optional<UrgencyOrderView> urgencyOrder) {
        this.urgencyOrder = urgencyOrder;
    }

    /** Helper: set an order; pass empty list for empty order. */
    public void setUrgencyOrder(UrgencyOrderView order) {
        this.urgencyOrder = Optional.ofNullable(order);
    }

    public void setRescueCases(List<RescueCaseView> rescueCases) {
        this.rescueCases = new ArrayList<>(rescueCases);
    }

    /** Helper: add unreachable case. */
    public void addRescueCase(RescueCaseView c) {
        this.rescueCases.add(c);
    }

    /** Helper: set no order. */
    public void clearUrgencyOrder() {
        this.urgencyOrder = Optional.empty();
    }

    public void setSimulatedTime(LocalDateTime simulatedTime) {
        this.simulatedTime = simulatedTime;
    }

    @Override
    public Optional<UrgencyOrderView> urgencyOrder() {
        return urgencyOrder;
    }

    @Override
    public List<RescueCaseView> rescueCases() {
        return Collections.unmodifiableList(new ArrayList<>(rescueCases));
    }

    @Override
    public LocalDateTime currentSimulatedTime() {
        return simulatedTime;
    }
}
