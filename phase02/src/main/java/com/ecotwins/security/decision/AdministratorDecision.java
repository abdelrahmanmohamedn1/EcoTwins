package com.ecotwins.security.decision;

import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Signed Administrator decision (FR-023). Carries timestamp + one-time number; verified before effect (FR-024).
 *
 * @param decisionId      unique id
 * @param administratorId registered ADMINISTRATOR id
 * @param decisionType    kind of decision
 * @param subjectId       what it applies to
 * @param attributes      extra data (sorted canonical form for signing; unmodifiable)
 * @param timestamp       UTC; required
 * @param nonce           one-time number; required
 * @param signature       Ed25519 signature over canonical bytes
 */
public record AdministratorDecision(
        String decisionId,
        String administratorId,
        String decisionType,
        String subjectId,
        Map<String, String> attributes,
        Instant timestamp,
        String nonce,
        byte[] signature) {

    public AdministratorDecision {
        if (decisionId == null || decisionId.isBlank()) {
            throw new IllegalArgumentException("decisionId must be non-blank");
        }
        if (administratorId == null || administratorId.isBlank()) {
            throw new IllegalArgumentException("administratorId must be non-blank");
        }
        if (decisionType == null || decisionType.isBlank()) {
            throw new IllegalArgumentException("decisionType must be non-blank");
        }
        if (subjectId == null || subjectId.isBlank()) {
            throw new IllegalArgumentException("subjectId must be non-blank");
        }
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        if (nonce == null || nonce.isBlank()) {
            throw new IllegalArgumentException("nonce must be non-blank");
        }
        Objects.requireNonNull(signature, "signature must not be null");
        TreeMap<String, String> copy = new TreeMap<>();
        if (attributes != null) {
            for (Map.Entry<String, String> e : attributes.entrySet()) {
                if (e.getKey() == null) {
                    throw new IllegalArgumentException("attribute key must not be null");
                }
                copy.put(e.getKey(), e.getValue());
            }
        }
        attributes = java.util.Collections.unmodifiableMap(copy);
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
        if (!(o instanceof AdministratorDecision other)) {
            return false;
        }
        return decisionId.equals(other.decisionId) && administratorId.equals(other.administratorId)
                && decisionType.equals(other.decisionType) && subjectId.equals(other.subjectId)
                && attributes.equals(other.attributes) && timestamp.equals(other.timestamp)
                && nonce.equals(other.nonce) && java.security.MessageDigest.isEqual(signature, other.signature);
    }

    @Override
    public int hashCode() {
        int r = decisionId.hashCode();
        r = 31 * r + administratorId.hashCode();
        r = 31 * r + decisionType.hashCode();
        r = 31 * r + subjectId.hashCode();
        r = 31 * r + attributes.hashCode();
        r = 31 * r + timestamp.hashCode();
        r = 31 * r + nonce.hashCode();
        r = 31 * r + Arrays.hashCode(signature);
        return r;
    }
}
