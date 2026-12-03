package com.ecotwins.security.signal;

import com.ecotwins.security.crypto.CanonicalEncoder;

import java.util.Map;
import java.util.TreeMap;

/** Canonical, length-prefixed signing input for {@link SignalCommand}; parameter order independent. */
final class SignalCommandCanonical {

    static final String CONTEXT = "EcoTwins/SignalCommand/v1";

    private SignalCommandCanonical() {
    }

    static byte[] unsignedBytes(SignalCommand c) {
        return unsignedBytes(c.commandId(), c.signalId(), c.commandType(), c.parameters(),
                c.authorizingDecisionId(), c.timestamp(), c.nonce());
    }

    static byte[] unsignedBytes(String commandId, String signalId, String commandType, Map<String, String> parameters,
                                String authorizingDecisionId, java.time.Instant timestamp, String nonce) {
        CanonicalEncoder enc = new CanonicalEncoder();
        enc.addString(CONTEXT);
        enc.addString(commandId);
        enc.addString(signalId);
        enc.addString(commandType);
        TreeMap<String, String> sorted = new TreeMap<>();
        if (parameters != null) {
            sorted.putAll(parameters);
        }
        enc.addLong(sorted.size());
        for (Map.Entry<String, String> e : sorted.entrySet()) {
            enc.addString(e.getKey());
            enc.addString(e.getValue() == null ? "" : e.getValue());
        }
        enc.addString(authorizingDecisionId);
        enc.addLong(timestamp.toEpochMilli());
        enc.addString(nonce);
        return enc.toByteArray();
    }
}
