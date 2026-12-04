package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.model.SecurityStatusView;
import com.ecotwins.demo.security.SecurityEventType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Builds {@link SecurityStatusView}; sorts by real time then event id; explicit
 * empty/unavailable. No emergency/rescue/forecast domain state.
 */
public final class SecurityViewBuilder {

    public SecurityStatusView build(LocalDateTime simulatedTime, List<SecurityEventView> events) {
        List<SecurityEventView> ordered = sort(events);
        SecurityStatusSummaryBuilder summary = new SecurityStatusSummaryBuilder();
        var s = summary.summarize(ordered);
        return new SecurityStatusView(simulatedTime, ordered, s.countsByType(), s.rejectedCount(),
                s.redactedCount(), DataAvailability.AVAILABLE, null);
    }

    public SecurityStatusView unavailable(LocalDateTime simulatedTime, String reason) {
        return new SecurityStatusView(simulatedTime, List.of(),
                java.util.Collections.emptyMap(), 0, 0, DataAvailability.UNAVAILABLE,
                reason == null || reason.isBlank() ? "security data unavailable" : reason);
    }

    public List<SecurityEventView> sort(List<SecurityEventView> events) {
        List<SecurityEventView> ordered = new ArrayList<>(events == null ? List.of() : events);
        ordered.sort(Comparator.comparing(SecurityEventView::realTime).thenComparing(SecurityEventView::eventId));
        return ordered;
    }
}
