package com.ecotwins.demo.view;

import com.ecotwins.demo.error.DemoException;
import com.ecotwins.demo.model.IntegratedView;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/** Jackson codec for {@link IntegratedView}; JavaTimeModule; ISO-8601; immutable output; malformed rejected. */
public final class IntegrationViewJsonCodec {

    private final ObjectMapper mapper;

    public IntegrationViewJsonCodec() {
        this.mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    public String encode(IntegratedView view) {
        try {
            return mapper.writeValueAsString(view);
        } catch (Exception e) {
            throw new DemoException("failed to encode integrated view", e);
        }
    }

    public IntegratedView decode(String json) {
        if (json == null || json.isBlank()) {
            throw new DemoException("malformed integrated view JSON: blank");
        }
        try {
            return mapper.readValue(json, IntegratedView.class);
        } catch (Exception e) {
            throw new DemoException("malformed integrated view JSON", e);
        }
    }
}
