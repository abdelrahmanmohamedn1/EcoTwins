package com.ecotwins.security.domain;

/** Role of a {@link RegisteredSender} in the EcoTwins trust layer (FR-002). */
public enum SenderCategory {
    ADMINISTRATOR,
    DEMO_FEED,
    INSTITUTIONAL_SENDER,
    DRIVER,
    SIGNAL_CONTROLLER
}
