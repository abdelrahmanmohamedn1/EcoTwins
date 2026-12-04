package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.error.EvaluationException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/** Jackson codec for {@link EvaluationReport}; ISO-8601; malformed input rejected. */
public final class EvaluationReportJsonCodec {

    private final ObjectMapper mapper;

    public EvaluationReportJsonCodec() {
        this.mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    public String encode(EvaluationReport report) {
        try {
            return mapper.writeValueAsString(report);
        } catch (Exception e) {
            throw new EvaluationException("failed to encode evaluation report", e);
        }
    }

    public EvaluationReport decode(String json) {
        if (json == null || json.isBlank()) {
            throw new EvaluationException("malformed evaluation report JSON: blank");
        }
        try {
            return mapper.readValue(json, EvaluationReport.class);
        } catch (Exception e) {
            throw new EvaluationException("malformed evaluation report JSON", e);
        }
    }
}
