package com.ecotwins.demo.evaluation;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

/** Produces EvaluationReport with deterministic metric order + metadata. */
public final class EvaluationReportBuilder {

    public static final String CALCULATION_METHOD_VERSION = "phase08-eval-1";

    public EvaluationReport build(String reportId, String runId, String scenarioId, String baselinePlanId,
                                  LocalDateTime from, LocalDateTime to, List<MetricComparison> metrics,
                                  EvaluationConclusion conclusion, List<String> assumptions, List<String> warnings,
                                  Instant generatedAt) {
        return new EvaluationReport(reportId, runId, scenarioId, baselinePlanId, from, to, metrics,
                conclusion, assumptions, warnings, CALCULATION_METHOD_VERSION, true, generatedAt);
    }
}
