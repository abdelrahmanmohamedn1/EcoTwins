package com.ecotwins.security.registry;

import com.ecotwins.security.domain.CredentialRecord;
import com.ecotwins.security.domain.RegisteredSender;
import com.ecotwins.security.domain.SenderStatus;
import com.ecotwins.security.error.RegistrationException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Thread-safe in-memory {@link SenderRegistry} (FR-004, FR-005). */
public final class InMemorySenderRegistry implements SenderRegistry {

    private final ConcurrentMap<String, RegisteredSender> senders = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, CredentialRecord> credentials = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, String> keyOwners = new ConcurrentHashMap<>();

    @Override
    public synchronized void add(RegisteredSender sender, List<CredentialRecord> creds) {
        if (sender == null) {
            throw new RegistrationException("sender must not be null");
        }
        if (senders.containsKey(sender.senderId())) {
            throw new RegistrationException("duplicate senderId");
        }
        List<CredentialRecord> credentialList = creds == null ? List.of() : creds;
        // validate all first (fail closed, no partial registration)
        for (CredentialRecord c : credentialList) {
            if (c == null) {
                throw new RegistrationException("credential must not be null");
            }
            if (!c.ownerSenderId().equals(sender.senderId())) {
                throw new RegistrationException("credential owner mismatch");
            }
            if (keyOwners.containsKey(c.keyId()) || credentials.containsKey(c.keyId())) {
                throw new RegistrationException("duplicate credential key binding");
            }
        }
        // key ids referenced by sender must not already be bound to another sender
        checkKeyNotOwnedElsewhere(sender.signingKeyId(), sender.senderId());
        checkKeyNotOwnedElsewhere(sender.encryptionKeyId(), sender.senderId());
        if (sender.signingKeyId().equals(sender.encryptionKeyId())) {
            throw new RegistrationException("signing and encryption keys must differ");
        }

        senders.put(sender.senderId(), sender);
        for (CredentialRecord c : credentialList) {
            credentials.put(c.keyId(), c);
            keyOwners.put(c.keyId(), c.ownerSenderId());
        }
    }

    @Override
    public synchronized void updateStatus(String senderId, SenderStatus status, Instant at) {
        RegisteredSender existing = requireSender(senderId);
        if (status == null) {
            throw new RegistrationException("status must not be null");
        }
        RegisteredSender updated;
        switch (status) {
            case ACTIVE -> updated = existing.withStatus(SenderStatus.ACTIVE, null, existing.revokedAt());
            case SUSPENDED -> updated = existing.withStatus(SenderStatus.SUSPENDED, at, existing.revokedAt());
            case REVOKED -> updated = existing.withStatus(SenderStatus.REVOKED, existing.suspendedAt(), at);
            default -> throw new RegistrationException("unsupported status");
        }
        senders.put(senderId, updated);
    }

    @Override
    public synchronized void updateSender(RegisteredSender sender) {
        if (sender == null) {
            throw new RegistrationException("sender must not be null");
        }
        requireSender(sender.senderId());
        senders.put(sender.senderId(), sender);
    }

    @Override
    public synchronized void addCredential(CredentialRecord credential) {
        if (credential == null) {
            throw new RegistrationException("credential must not be null");
        }
        if (keyOwners.containsKey(credential.keyId()) || credentials.containsKey(credential.keyId())) {
            throw new RegistrationException("duplicate credential key binding");
        }
        if (!senders.containsKey(credential.ownerSenderId())) {
            throw new RegistrationException("credential owner unknown");
        }
        credentials.put(credential.keyId(), credential);
        keyOwners.put(credential.keyId(), credential.ownerSenderId());
    }

    @Override
    public synchronized void updateCredential(CredentialRecord credential) {
        if (credential == null) {
            throw new RegistrationException("credential must not be null");
        }
        if (!credentials.containsKey(credential.keyId())) {
            throw new RegistrationException("unknown credential key");
        }
        credentials.put(credential.keyId(), credential);
    }

    @Override
    public Optional<RegisteredSender> findBySenderId(String senderId) {
        if (senderId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(senders.get(senderId));
    }

    @Override
    public boolean exists(String senderId) {
        return senderId != null && senders.containsKey(senderId);
    }

    @Override
    public List<RegisteredSender> all() {
        List<RegisteredSender> out = new ArrayList<>(senders.values());
        out.sort(Comparator.comparing(RegisteredSender::senderId));
        return out;
    }

    @Override
    public Optional<CredentialRecord> findCredential(String keyId) {
        if (keyId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(credentials.get(keyId));
    }

    @Override
    public List<CredentialRecord> credentialsFor(String senderId) {
        List<CredentialRecord> out = new ArrayList<>();
        if (senderId != null) {
            for (CredentialRecord c : credentials.values()) {
                if (c.ownerSenderId().equals(senderId)) {
                    out.add(c);
                }
            }
        }
        out.sort(Comparator.comparing(CredentialRecord::keyId));
        return out;
    }

    private RegisteredSender requireSender(String senderId) {
        RegisteredSender existing = senders.get(senderId);
        if (existing == null) {
            throw new RegistrationException("unknown sender");
        }
        return existing;
    }

    private void checkKeyNotOwnedElsewhere(String keyId, String ownerSenderId) {
        String owner = keyOwners.get(keyId);
        if (owner != null && !owner.equals(ownerSenderId)) {
            throw new RegistrationException("key id already bound to another sender");
        }
    }

}




