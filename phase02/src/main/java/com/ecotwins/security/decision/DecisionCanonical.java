package com.ecotwins.security.decision;

import com.ecotwins.security.crypto.CanonicalEncoder;

import java.util.Map;
import java.util.TreeMap;

/** Canonical, length-prefixed signing input for {@link AdministratorDecision}; attribute order independent. */
final class DecisionCanonical {

    static final String CONTEXT = "EcoTwins/AdministratorDecision/v1";

    private DecisionCanonical() {
    }

    static byte[] unsignedBytes(String decisionId, String administratorId, String decisionType, String subjectId,
                                Map<String, String> attributes, java.time.Instant timestamp, String nonce) {
        CanonicalEncoder enc = new CanonicalEncoder();
        enc.addString(CONTEXT);
        enc.addString(decisionId);
        enc.addString(administratorId);
        enc.addString(decisionType);
        enc.addString(subjectId);
        TreeMap<String, String> sorted = new TreeMap<>();
        if (attributes != null) {
            sorted.putAll(attributes);
        }
        enc.addLong(sorted.size());
        for (Map.Entry<String, String> e : sorted.entrySet()) {
            enc.addString(e.getKey());
            enc.addString(e.getValue() == null ? "" : e.getValue());
        }
        enc.addLong(timestamp.toEpochMilli());
        enc.addString(nonce);
        return enc.toByteArray();
    }

    static byte[] unsignedBytes(AdministratorDecision d) {
        return unsignedBytes(d.decisionId(), d.administratorId(), d.decisionType(), d.subjectId(),
                d.attributes(), d.timestamp(), d.nonce());
    }
}
