package com.ecotwins.demo.audit;

import com.ecotwins.demo.error.DemoException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/** Jackson codec for {@link AuditTrace}; JavaTimeModule; ISO-8601; malformed rejected. */
public final class AuditTraceJsonCodec {

    private final ObjectMapper mapper;

    public AuditTraceJsonCodec() {
        this.mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    public String encode(AuditTrace trace) {
        try {
            return mapper.writeValueAsString(trace);
        } catch (Exception e) {
            throw new DemoException("failed to encode audit trace", e);
        }
    }

    public AuditTrace decode(String json) {
        if (json == null || json.isBlank()) {
            throw new DemoException("malformed audit trace JSON: blank");
        }
        try {
            return mapper.readValue(json, AuditTrace.class);
        } catch (Exception e) {
            throw new DemoException("malformed audit trace JSON", e);
        }
    }
}
