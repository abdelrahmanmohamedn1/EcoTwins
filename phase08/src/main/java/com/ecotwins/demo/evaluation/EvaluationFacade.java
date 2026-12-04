package com.ecotwins.demo.evaluation;

import com.ecotwins.demo.audit.IntegrationAuditPort;
import com.ecotwins.demo.error.EvaluationException;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.scenario.ScenarioCatalog;
import com.ecotwins.demo.source.BaselineMetricSource;
import com.ecotwins.demo.source.ScenarioMetricSource;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Public evaluation facade. */
public final class EvaluationFacade {

    private final EvaluationService service;
    private final EvaluationReportStore store;
    private final EvaluationReportJsonCodec codec = new EvaluationReportJsonCodec();

    public EvaluationFacade(EvaluationService service, EvaluationReportStore store) {
        this.service = service;
        this.store = store;
    }

    public EvaluationFacade(EvaluationReportStore store, ScenarioCatalog catalog, IntegrationAuditPort auditPort) {
        this(new EvaluationService(store, catalog, auditPort), store);
    }

    public EvaluationReport evaluate(ScenarioRun run, LocalDateTime from, LocalDateTime to,
                                     BaselineMetricSource baselineMetricSource, ScenarioMetricSource scenarioMetricSource,
                                     LocalDateTime simulatedNow, Instant realNow) {
        return service.evaluate(run, from, to, baselineMetricSource, scenarioMetricSource, simulatedNow, realNow);
    }

    public Optional<EvaluationReport> report(String reportId) {
        return store.find(reportId);
    }

    public List<EvaluationReport> reports() {
        return store.all();
    }

    public String reportJson(String reportId) {
        EvaluationReport report = store.find(reportId).orElseThrow(() -> new EvaluationException("unknown report: " + reportId));
        return codec.encode(report);
    }

    public String encode(EvaluationReport report) {
        return codec.encode(report);
    }

    public com.ecotwins.demo.audit.IntegrationAuditService auditService() {
        return service.auditService();
    }
}
