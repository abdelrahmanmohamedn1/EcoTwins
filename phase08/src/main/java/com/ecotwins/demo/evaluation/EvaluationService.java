package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.audit.EvaluationAuditMapper;
import com.ecotwins.demo.audit.IntegrationAuditPort;
import com.ecotwins.demo.audit.IntegrationAuditService;
import com.ecotwins.demo.config.DemoDefaults;
import com.ecotwins.demo.error.EvaluationException;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.model.ScenarioDefinition;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.scenario.ScenarioCatalog;
import com.ecotwins.demo.source.BaselineMetricSource;
import com.ecotwins.demo.source.ScenarioMetricSource;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Reproducible baseline evaluation. Never invents metrics; missing metrics
 * UNAVAILABLE; time-range validated; only COMPLETED/INCOMPLETE runs; uses
 * scenario assumptions; results labelled simulated; report stored; audited;
 * no caller-clock reads. Repeated evaluation + report-store failure handled.
 */
public final class EvaluationService {

    private final EvaluationReportStore store;
    private final ScenarioCatalog catalog;
    private final IntegrationAuditPort auditPort;
    private final IntegrationAuditService auditService;
    private final EvaluationAuditMapper audit;
    private final BaselineComparisonBuilder comparisonBuilder = new BaselineComparisonBuilder();
    private final EvaluationReportBuilder reportBuilder = new EvaluationReportBuilder();
    private final String baselinePlanId;
    private final Duration evaluationMaxDuration;
    private final double epsilon;

    public EvaluationService(EvaluationReportStore store, ScenarioCatalog catalog, IntegrationAuditPort auditPort) {
        this(store, catalog, auditPort, DemoDefaults.BASELINE_PLAN_ID, DemoDefaults.EVALUATION_MAX_DURATION,
                DemoDefaults.IMPROVEMENT_EPSILON);
    }

    public EvaluationService(EvaluationReportStore store, ScenarioCatalog catalog, IntegrationAuditPort auditPort,
                             String baselinePlanId, Duration evaluationMaxDuration, double epsilon) {
        this.store = Objects.requireNonNull(store, "store must not be null");
        this.catalog = Objects.requireNonNull(catalog, "catalog must not be null");
        this.auditPort = Objects.requireNonNull(auditPort, "auditPort must not be null");
        this.auditService = new IntegrationAuditService(auditPort);
        this.audit = new EvaluationAuditMapper(auditService);
        this.baselinePlanId = baselinePlanId == null ? DemoDefaults.BASELINE_PLAN_ID : baselinePlanId;
        this.evaluationMaxDuration = evaluationMaxDuration == null ? DemoDefaults.EVALUATION_MAX_DURATION : evaluationMaxDuration;
        this.epsilon = epsilon;
    }

    public EvaluationReport evaluate(ScenarioRun run, LocalDateTime from, LocalDateTime to,
                                     BaselineMetricSource baselineMetricSource, ScenarioMetricSource scenarioMetricSource,
                                     LocalDateTime simulatedNow, Instant realNow) {
        Objects.requireNonNull(run, "run must not be null");
        Objects.requireNonNull(from, "from must not be null");
        Objects.requireNonNull(to, "to must not be null");
        Objects.requireNonNull(simulatedNow, "simulatedNow must not be null");
        Objects.requireNonNull(realNow, "realNow must not be null");

        String runId = run.runId();
        audit.evaluationRequested(runId, simulatedNow, realNow);
        try {
            // time range validation
            if (!from.isBefore(to)) {
                throw new EvaluationException("from must be before to");
            }
            Duration range = Duration.between(from, to);
            if (range.compareTo(evaluationMaxDuration) > 0) {
                throw new EvaluationException("evaluation range exceeds max duration " + evaluationMaxDuration);
            }
            // only completed or incomplete runs
            if (run.status() != RunStatus.COMPLETED && run.status() != RunStatus.INCOMPLETE) {
                throw new EvaluationException("only COMPLETED or INCOMPLETE runs can be evaluated, was " + run.status());
            }

            ScenarioDefinition definition = catalog.find(run.scenarioId()).orElse(null);
            List<String> assumptions = new ArrayList<>();
            assumptions.add("Simulation-only; results are not real-world field performance");
            assumptions.add("Baseline Signal Plan " + baselinePlanId + " without ambulance priority");
            if (definition != null) {
                assumptions.addAll(definition.assumptions());
            }

            // baseline metrics
            Map<String, EvaluationMetricValue> baseline = Map.of();
            List<String> warnings = new ArrayList<>();
            try {
                Optional<Map<String, EvaluationMetricValue>> b = baselineMetricSource == null
                        ? Optional.empty()
                        : baselineMetricSource.baselineMetrics(baselinePlanId, from, to);
                if (b.isPresent()) {
                    baseline = b.get();
                } else {
                    warnings.add("no supported baseline; metrics UNAVAILABLE");
                }
            } catch (RuntimeException e) {
                warnings.add("baseline source failed; metrics UNAVAILABLE: " + e.getClass().getSimpleName());
            }

            // scenario metrics
            Map<String, EvaluationMetricValue> scenario = Map.of();
            try {
                Map<String, EvaluationMetricValue> s = scenarioMetricSource == null
                        ? Map.of()
                        : scenarioMetricSource.scenarioMetrics(run, from, to);
                if (s != null) {
                    scenario = s;
                }
            } catch (RuntimeException e) {
                warnings.add("scenario metric source failed; metrics UNAVAILABLE: " + e.getClass().getSimpleName());
            }

            List<MetricComparison> metrics = comparisonBuilder.compareAll(baseline, scenario, epsilon);
            EvaluationConclusion conclusion = comparisonBuilder.conclusion(metrics);

            // audit unavailable metrics
            for (MetricComparison m : metrics) {
                if (m.availability() == MetricAvailability.UNAVAILABLE) {
                    audit.unavailableMetric(runId, m.metricKey(), m.unavailableReason(), simulatedNow, realNow, null);
                }
            }

            // deterministic report id
            String reportId;
            if (store instanceof InMemoryEvaluationReportStore mem) {
                reportId = mem.nextReportId(runId);
            } else {
                reportId = "EVAL-" + runId + "-1";
            }

            EvaluationReport report = reportBuilder.build(reportId, runId, run.scenarioId(), baselinePlanId,
                    from, to, metrics, conclusion, assumptions, warnings, realNow);

            // report-store failure must not lose in-memory result; surface honestly
            try {
                store.save(report);
            } catch (RuntimeException storeError) {
                warnings.add("report store failed; result returned in-memory: " + storeError.getClass().getSimpleName());
                // rebuild with warning; attempt best-effort no-op
                report = reportBuilder.build(reportId, runId, run.scenarioId(), baselinePlanId, from, to, metrics,
                        conclusion, assumptions, warnings, realNow);
            }

            audit.reportGenerated(runId, report.reportId(), simulatedNow, realNow, null);
            return report;
        } catch (EvaluationException e) {
            audit.failed(runId, e.getMessage(), simulatedNow, realNow);
            throw e;
        } catch (RuntimeException e) {
            audit.failed(runId, e.getClass().getSimpleName(), simulatedNow, realNow);
            throw new EvaluationException("evaluation failed", e);
        }
    }

    public IntegrationAuditService auditService() {
        return auditService;
    }

    public Optional<EvaluationReport> report(String reportId) {
        return store.find(reportId);
    }

    public List<EvaluationReport> reports() {
        return store.all();
    }
}
