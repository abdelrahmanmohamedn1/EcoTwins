package com.ecotwins.demo.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Urgency order view. Empty/unavailable is explicit.
 *
 * @param generatedAt       non-null generation time
 * @param entries           immutable ranked entries
 * @param availability      availability
 * @param unavailableReason reason when unavailable (nullable)
 */
public record UrgencyOrderView(
        LocalDateTime generatedAt,
        List<UrgencyEntryView> entries,
        DataAvailability availability,
        String unavailableReason) {

    public UrgencyOrderView {
        Objects.requireNonNull(generatedAt, "generatedAt must not be null");
        List<UrgencyEntryView> copy = new ArrayList<>();
        if (entries != null) {
            copy.addAll(entries);
        }
        entries = Collections.unmodifiableList(copy);
        Objects.requireNonNull(availability, "availability must not be null");
    }
}
