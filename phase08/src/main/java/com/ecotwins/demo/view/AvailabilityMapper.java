package com.ecotwins.demo.view;

import com.ecotwins.demo.model.DataAvailability;
import com.ecotwins.demo.model.ViewAvailability;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Maps source availability/staleness to {@link DataAvailability} with a nonblank
 * reason whenever not available. Stale data is never presented as current.
 */
public final class AvailabilityMapper {

    private AvailabilityMapper() {
    }

    /** Re-wrap a source result applying staleness: data older than maxAge becomes STALE. */
    public static <T> ViewAvailability<T> applyStaleness(ViewAvailability<T> source, LocalDateTime simulatedNow, Duration maxAge) {
        if (source == null) {
            return ViewAvailability.unavailable("no source result", simulatedNow);
        }
        if (!source.isAvailable()) {
            return source;
        }
        LocalDateTime at = source.simulatedAt();
        if (maxAge != null && at != null && simulatedNow != null
                && Duration.between(at, simulatedNow).compareTo(maxAge) > 0) {
            return ViewAvailability.stale("data older than " + maxAge + " at " + at, at);
        }
        return source;
    }

    /** Map a nullable/boolean source availability to DataAvailability. */
    public static DataAvailability map(DataAvailability availability) {
        return availability == null ? DataAvailability.UNAVAILABLE : availability;
    }

    public static String nonblankReason(String reason, String fallback) {
        return (reason == null || reason.isBlank()) ? fallback : reason;
    }
}
