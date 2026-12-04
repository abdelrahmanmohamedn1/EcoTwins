package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.UrgencyEntryView;
import com.ecotwins.demo.model.UrgencyOrderView;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Builds {@link UrgencyOrderView}; preserves rank/eligibility; deterministic tie
 * display; empty/unavailable explicit.
 */
public final class UrgencyOrderViewBuilder {

    public UrgencyOrderView build(LocalDateTime generatedAt, List<UrgencyEntryView> entries) {
        List<UrgencyEntryView> ordered = new ArrayList<>(entries == null ? List.of() : entries);
        ordered.sort(Comparator.comparingInt(UrgencyEntryView::rank)
                .thenComparing(UrgencyEntryView::activeEmergencyId));
        DataAvailability availability = ordered.isEmpty() ? DataAvailability.AVAILABLE : DataAvailability.AVAILABLE;
        return new UrgencyOrderView(generatedAt, ordered, availability, null);
    }

    public UrgencyOrderView empty(LocalDateTime generatedAt) {
        return new UrgencyOrderView(generatedAt, List.of(), DataAvailability.AVAILABLE, null);
    }

    public UrgencyOrderView unavailable(LocalDateTime generatedAt, String reason) {
        return new UrgencyOrderView(generatedAt, List.of(), DataAvailability.UNAVAILABLE,
                reason == null || reason.isBlank() ? "urgency order unavailable" : reason);
    }
}
