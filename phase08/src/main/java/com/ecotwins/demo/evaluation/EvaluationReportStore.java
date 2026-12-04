package com.ecotwins.demo.evaluation;

import java.util.List;
import java.util.Optional;

/** Evaluation report persistence. */
public interface EvaluationReportStore {

    void save(EvaluationReport report);

    Optional<EvaluationReport> find(String reportId);

    List<EvaluationReport> all();
}
