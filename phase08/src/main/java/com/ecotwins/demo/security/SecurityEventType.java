package com.ecotwins.demo.security;

/** Security event categories surfaced in the read-only security view. */
public enum SecurityEventType {
    SENDER_AUTHENTICATION,
    INTEGRITY_CHECK,
    REPLAY_CHECK,
    ADMIN_DECISION_VERIFICATION,
    SIGNAL_COMMAND_VERIFICATION,
    SIGNAL_COMMAND_APPLICATION
}
