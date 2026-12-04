package com.ecotwins.demo.evaluation;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Reproducible baseline evaluation report. Always simulation-based.
 *
 * @param reportId               nonblank report id (EVAL-<runId>-<sequence>)
 * @param runId                  run id
 * @param scenarioId             scenario id
 * @param baselinePlanId         baseline plan id
 * @param from                   range start
 * @param to                     range end
 * @param metrics                immutable metric comparisons (deterministic order)
 * @param conclusion             overall conclusion
 * @param assumptions            immutable assumptions
 * @param warnings               immutable warnings
 * @param calculationMethodVersion calculation method version
 * @param simulationBased        true
 * @param generatedAt            non-null real generation time (caller-supplied)
 */
public record EvaluationReport(
        String reportId,
        String runId,
        String scenarioId,
        String baselinePlanId,
        LocalDateTime from,
        LocalDateTime to,
        List<MetricComparison> metrics,
        EvaluationConclusion conclusion,
        List<String> assumptions,
        List<String> warnings,
        String calculationMethodVersion,
        boolean simulationBased,
        Instant generatedAt) {

    public EvaluationReport {
        if (reportId == null || reportId.isBlank()) {
            throw new IllegalArgumentException("reportId must be nonblank");
        }
        Objects.requireNonNull(from, "from must not be null");
        Objects.requireNonNull(to, "to must not be null");
        Objects.requireNonNull(conclusion, "conclusion must not be null");
        Objects.requireNonNull(generatedAt, "generatedAt must not be null");
        metrics = copy(metrics);
        assumptions = copy(assumptions);
        warnings = copy(warnings);
    }

    private static <T> List<T> copy(List<T> in) {
        List<T> c = new ArrayList<>();
        if (in != null) {
            c.addAll(in);
        }
        return Collections.unmodifiableList(c);
    }
}
