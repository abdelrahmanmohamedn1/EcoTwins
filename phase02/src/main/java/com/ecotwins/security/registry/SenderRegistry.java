package com.ecotwins.security.registry;

import com.ecotwins.security.domain.CredentialRecord;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Registry of {@link RegisteredSender}s and their credentials (FR-001, FR-004, FR-010). */
public interface SenderRegistry {

    /** Add a sender + its initial credentials. Rejects duplicate senderId and duplicate key bindings. */
    void add(RegisteredSender sender, List<CredentialRecord> credentials);

    Optional<RegisteredSender> findBySenderId(String senderId);

    /** Transition sender status; {@code at} recorded as suspendedAt/revokedAt as appropriate. */
    void updateStatus(String senderId, SenderStatus status, Instant at);

    boolean exists(String senderId);

    List<RegisteredSender> all();

    /** Replace a sender record (e.g. key-id rotation). */
    void updateSender(RegisteredSender sender);

    /** Find a credential by key id. */
    Optional<CredentialRecord> findCredential(String keyId);

    /** All credentials owned by {@code senderId}. */
    List<CredentialRecord> credentialsFor(String senderId);

    /** Replace a credential record (key lifecycle). */
    void updateCredential(CredentialRecord credential);

    /** Add a new credential (key lifecycle); rejects duplicate key binding. */
    void addCredential(CredentialRecord credential);
}

