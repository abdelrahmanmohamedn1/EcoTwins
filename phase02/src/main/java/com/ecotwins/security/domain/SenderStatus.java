package com.ecotwins.security.domain;

/** Lifecycle status of a {@link RegisteredSender}. Only {@link #ACTIVE} senders may send. */
public enum SenderStatus {
    ACTIVE,
    SUSPENDED,
    REVOKED
}
