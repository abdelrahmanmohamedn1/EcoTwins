package com.ecotwins.security.domain;

/** Kinds of authenticated messages in the trust layer (FR-013). */
public enum MessageType {
    EMERGENCY_REPORT,
    SENSOR_READING,
    ADMINISTRATOR_DECISION,
    SIGNAL_COMMAND
}
