package com.ecotwins.security.signal;

import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Signed instruction from the Signal Controller to a Signal (FR-026, FR-027).
 *
 * @param commandId              unique id
 * @param signalId               target signal
 * @param commandType            timing change kind
 * @param parameters             extra data (sorted canonical form; unmodifiable)
 * @param authorizingDecisionId  id of the verified Administrator decision authorizing this command
 * @param timestamp              UTC; required
 * @param nonce                  one-time number; required
 * @param signature              Ed25519 signature with Signal Controller key over canonical bytes
 */
public record SignalCommand(
        String commandId,
        String signalId,
        String commandType,
        Map<String, String> parameters,
        String authorizingDecisionId,
        Instant timestamp,
        String nonce,
        byte[] signature) {

    public SignalCommand {
        if (commandId == null || commandId.isBlank()) {
            throw new IllegalArgumentException("commandId must be non-blank");
        }
        if (signalId == null || signalId.isBlank()) {
            throw new IllegalArgumentException("signalId must be non-blank");
        }
        if (commandType == null || commandType.isBlank()) {
            throw new IllegalArgumentException("commandType must be non-blank");
        }
        if (authorizingDecisionId == null || authorizingDecisionId.isBlank()) {
            throw new IllegalArgumentException("authorizingDecisionId must be non-blank");
        }
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        if (nonce == null || nonce.isBlank()) {
            throw new IllegalArgumentException("nonce must be non-blank");
        }
        Objects.requireNonNull(signature, "signature must not be null");
        TreeMap<String, String> copy = new TreeMap<>();
        if (parameters != null) {
            for (Map.Entry<String, String> e : parameters.entrySet()) {
                if (e.getKey() == null) {
                    throw new IllegalArgumentException("parameter key must not be null");
                }
                copy.put(e.getKey(), e.getValue());
            }
        }
        parameters = java.util.Collections.unmodifiableMap(copy);
        signature = signature.clone();
    }

    @Override
    public byte[] signature() {
        return signature.clone();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SignalCommand other)) {
            return false;
        }
        return commandId.equals(other.commandId) && signalId.equals(other.signalId)
                && commandType.equals(other.commandType) && parameters.equals(other.parameters)
                && authorizingDecisionId.equals(other.authorizingDecisionId) && timestamp.equals(other.timestamp)
                && nonce.equals(other.nonce) && java.security.MessageDigest.isEqual(signature, other.signature);
    }

    @Override
    public int hashCode() {
        int r = commandId.hashCode();
        r = 31 * r + signalId.hashCode();
        r = 31 * r + commandType.hashCode();
        r = 31 * r + parameters.hashCode();
        r = 31 * r + authorizingDecisionId.hashCode();
        r = 31 * r + timestamp.hashCode();
        r = 31 * r + nonce.hashCode();
        r = 31 * r + Arrays.hashCode(signature);
        return r;
    }
}
