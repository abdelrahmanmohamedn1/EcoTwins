package com.ecotwins.demo.model;

/** Availability of a dashboard data section. Only {@link #AVAILABLE} carries a value. */
public enum DataAvailability {
    AVAILABLE,
    STALE,
    UNAVAILABLE,
    INVALID,
    FAILED
}
