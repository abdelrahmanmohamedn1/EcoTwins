package com.ecotwins.demo.source;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.EmissionView;
import com.ecotwins.demo.model.TrafficView;
import com.ecotwins.demo.model.ViewAvailability;

import java.time.LocalDateTime;

/** Mutable in-memory {@link TwinViewSource} for tests/deterministic fixtures. */
public final class InMemoryTwinViewSource implements TwinViewSource {

    private ViewAvailability<TrafficView> traffic;
    private ViewAvailability<EmissionView> emissions;
    private LocalDateTime simulatedTime;

    public InMemoryTwinViewSource() {
        this.simulatedTime = LocalDateTime.of(2026, 1, 1, 8, 0);
        this.traffic = ViewAvailability.unavailable("no traffic set", simulatedTime);
        this.emissions = ViewAvailability.unavailable("no emissions set", simulatedTime);
    }

    public void setTraffic(ViewAvailability<TrafficView> traffic) {
        this.traffic = traffic;
    }

    public void setTrafficAvailable(TrafficView view) {
        this.traffic = ViewAvailability.available(view, view.simulatedTime());
    }

    public void setTrafficStale(String reason, LocalDateTime at) {
        this.traffic = ViewAvailability.stale(reason, at);
    }

    public void setTrafficUnavailable(String reason, LocalDateTime at) {
        this.traffic = ViewAvailability.unavailable(reason, at);
    }

    public void setTrafficFailed(String reason, LocalDateTime at) {
        this.traffic = ViewAvailability.failed(reason, at);
    }

    public void setTrafficInvalid(String reason, LocalDateTime at) {
        this.traffic = ViewAvailability.invalid(reason, at);
    }

    public void setEmissions(ViewAvailability<EmissionView> emissions) {
        this.emissions = emissions;
    }

    public void setEmissionsAvailable(EmissionView view) {
        this.emissions = ViewAvailability.available(view, view.simulatedTime());
    }

    public void setEmissionsStale(String reason, LocalDateTime at) {
        this.emissions = ViewAvailability.stale(reason, at);
    }

    public void setSimulatedTime(LocalDateTime simulatedTime) {
        this.simulatedTime = simulatedTime;
    }

    /** Helper to set stale/available emission data for scene tests. */
    public void setEmissionData(boolean available, boolean stale) {
        if (available) {
            // caller should provide a concrete EmissionView; here we only toggle availability flags state
        }
        if (stale) {
            this.emissions = ViewAvailability.stale("stale emissions", simulatedTime);
        } else if (!available) {
            this.emissions = ViewAvailability.unavailable("no emissions", simulatedTime);
        }
    }

    @Override
    public ViewAvailability<TrafficView> trafficView(LocalDateTime simulatedNow) {
        return traffic;
    }

    @Override
    public ViewAvailability<EmissionView> emissionView(LocalDateTime simulatedNow) {
        return emissions;
    }

    @Override
    public LocalDateTime currentSimulatedTime() {
        return simulatedTime;
    }

    public DataAvailability trafficAvailability() {
        return traffic.availability();
    }
}
