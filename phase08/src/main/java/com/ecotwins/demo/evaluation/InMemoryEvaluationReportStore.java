package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.error.EvaluationException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;

/**
 * In-memory {@link EvaluationReportStore}. Idempotent identical saves; conflicting
 * save rejection; deterministic sequence-based report ids available for tests;
 * production ids use {@code EVAL-<runId>-<sequence>}.
 */
public final class InMemoryEvaluationReportStore implements EvaluationReportStore {

    private final Map<String, EvaluationReport> byId = new LinkedHashMap<>();
    private int sequence = 0;

    @Override
    public synchronized void save(EvaluationReport report) {
        Objects.requireNonNull(report, "report must not be null");
        EvaluationReport existing = byId.get(report.reportId());
        if (existing != null) {
            if (existing.equals(report)) {
                return; // idempotent identical save
            }
            throw new EvaluationException("conflicting save for report id: " + report.reportId());
        }
        byId.put(report.reportId(), report);
    }

    @Override
    public synchronized Optional<EvaluationReport> find(String reportId) {
        return Optional.ofNullable(byId.get(reportId));
    }

    @Override
    public synchronized List<EvaluationReport> all() {
        return Collections.unmodifiableList(new ArrayList<>(byId.values()));
    }

    /** Deterministic next id EVAL-<runId>-<sequence>. */
    public synchronized String nextReportId(String runId) {
        sequence += 1;
        return "EVAL-" + runId + "-" + sequence;
    }
}
