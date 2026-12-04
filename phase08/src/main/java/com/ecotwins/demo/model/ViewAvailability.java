package com.ecotwins.demo.model;

import com.ecotwins.demo.error.DemoException;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Availability-wrapped view value.
 *
 * <p>Invariant: {@link DataAvailability#AVAILABLE} implies {@code value != null} and
 * {@code reason == null}; every non-available state implies {@code value == null}
 * and a nonblank {@code reason}. Stale data is never silently shown as current.
 *
 * @param availability availability label; never null
 * @param value        present only when available
 * @param reason       nonblank explanation when not available; null when available
 * @param simulatedAt  simulated time of the (attempted) data; never null
 */
public record ViewAvailability<T>(
        DataAvailability availability,
        T value,
        String reason,
        LocalDateTime simulatedAt) {

    public ViewAvailability {
        Objects.requireNonNull(availability, "availability must not be null");
        Objects.requireNonNull(simulatedAt, "simulatedAt must not be null");
        if (availability == DataAvailability.AVAILABLE) {
            if (value == null) {
                throw new IllegalArgumentException("available view must carry a non-null value");
            }
            if (reason != null) {
                throw new IllegalArgumentException("available view must not carry a reason");
            }
        } else {
            if (value != null) {
                throw new IllegalArgumentException("non-available view must not carry a value");
            }
            if (reason == null || reason.isBlank()) {
                throw new IllegalArgumentException("non-available view requires a nonblank reason");
            }
        }
    }

    public static <T> ViewAvailability<T> available(T value, LocalDateTime simulatedAt) {
        return new ViewAvailability<>(DataAvailability.AVAILABLE, value, null, simulatedAt);
    }

    public static <T> ViewAvailability<T> stale(String reason, LocalDateTime simulatedAt) {
        return new ViewAvailability<>(DataAvailability.STALE, null, requireReason(reason), simulatedAt);
    }

    public static <T> ViewAvailability<T> unavailable(String reason, LocalDateTime simulatedAt) {
        return new ViewAvailability<>(DataAvailability.UNAVAILABLE, null, requireReason(reason), simulatedAt);
    }

    public static <T> ViewAvailability<T> invalid(String reason, LocalDateTime simulatedAt) {
        return new ViewAvailability<>(DataAvailability.INVALID, null, requireReason(reason), simulatedAt);
    }

    public static <T> ViewAvailability<T> failed(String reason, LocalDateTime simulatedAt) {
        return new ViewAvailability<>(DataAvailability.FAILED, null, requireReason(reason), simulatedAt);
    }

    public boolean isAvailable() {
        return availability == DataAvailability.AVAILABLE;
    }

    /** Value or throw {@link DemoException}. */
    public T requireValue() {
        if (!isAvailable()) {
            throw new DemoException("view not available: " + availability + " (" + reason + ")");
        }
        return value;
    }

    private static String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason must be nonblank");
        }
        return reason;
    }
}
