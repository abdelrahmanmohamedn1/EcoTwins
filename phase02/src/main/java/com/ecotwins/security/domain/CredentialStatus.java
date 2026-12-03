package com.ecotwins.security.domain;

/** Lifecycle status of a {@link CredentialRecord} (FR-011). {@link #REVOKED} is terminal. */
public enum CredentialStatus {
    ACTIVE,
    RETIRED,
    REVOKED
}
