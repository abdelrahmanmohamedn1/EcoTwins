package com.ecotwins.demo.web;

import com.ecotwins.demo.audit.AuditTraceJsonCodec;
import com.ecotwins.demo.audit.IntegrationAuditPort;
import com.ecotwins.demo.audit.RunTraceService;
import com.ecotwins.demo.error.ScenarioException;
import com.ecotwins.demo.evaluation.EvaluationFacade;
import com.ecotwins.demo.evaluation.EvaluationReportJsonCodec;
import com.ecotwins.demo.model.IntegratedView;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.scenario.ScenarioFacade;
import com.ecotwins.demo.view.IntegrationViewJsonCodec;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * JDK HttpServer handler. GET routes are read-only; mutations use explicit POST
 * actions. Unknown paths 404; invalid transitions 4xx. No domain mutation from GET.
 */
public final class DemoApiHandler implements HttpHandler {

    private static final Instant DEFAULT_REAL = Instant.parse("2026-01-01T08:00:00Z");
    private static final LocalDateTime DEFAULT_SIMULATED = LocalDateTime.of(2026, 1, 1, 8, 0);

    private final ScenarioFacade scenarioFacade;
    private final EvaluationFacade evaluationFacade;
    private final IntegrationAuditPort auditPort;
    private final RunTraceService runTraceService = new RunTraceService();
    private final IntegrationViewJsonCodec viewCodec = new IntegrationViewJsonCodec();
    private final AuditTraceJsonCodec auditCodec = new AuditTraceJsonCodec();
    private final ObjectMapper mapper;

    public DemoApiHandler(ScenarioFacade scenarioFacade, EvaluationFacade evaluationFacade, IntegrationAuditPort auditPort,
                          ObjectMapper mapper) {
        this.scenarioFacade = scenarioFacade;
        this.evaluationFacade = evaluationFacade;
        this.auditPort = auditPort;
        this.mapper = mapper;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod().toUpperCase(java.util.Locale.ROOT);
            String path = exchange.getRequestURI().getPath();
            if (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }
            if (method.equals("GET")) {
                handleGet(exchange, path);
            } else if (method.equals("POST")) {
                handlePost(exchange, path);
            } else {
                send(exchange, 405, "{\"error\":\"method not allowed\"}");
            }
        } catch (ScenarioException e) {
            send(exchange, 409, errorJson(e.getMessage()));
        } catch (RuntimeException e) {
            send(exchange, 400, errorJson(e.getClass().getSimpleName() + ": " + e.getMessage()));
        } finally {
            exchange.close();
        }
    }

    private void handleGet(HttpExchange exchange, String path) throws IOException {
        if (path.equals("/api/demo/scenarios")) {
            send(exchange, 200, mapper.writeValueAsString(scenarioFacade.scenarios()));
            return;
        }
        String[] parts = path.split("/");
        if (parts.length >= 4 && parts[1].equals("api") && parts[2].equals("demo") && parts[3].equals("runs")) {
            String runId = parts[4];
            if (parts.length == 5) {
                Optional<ScenarioRun> run = scenarioFacade.run(runId);
                if (run.isEmpty()) {
                    send(exchange, 404, errorJson("unknown run: " + runId));
                } else {
                    send(exchange, 200, mapper.writeValueAsString(run.get()));
                }
                return;
            }
            if (parts.length == 6) {
                switch (parts[5]) {
                    case "view" -> {
                        Optional<ScenarioRun> run = scenarioFacade.run(runId);
                        if (run.isEmpty()) {
                            send(exchange, 404, errorJson("unknown run: " + runId));
                        } else {
                            IntegratedView view = scenarioFacade.view(runId, run.get().lastSimulatedAt());
                            send(exchange, 200, viewCodec.encode(view));
                        }
                        return;
                    }
                    case "evaluation" -> {
                        var reports = evaluationFacade.reports().stream().filter(r -> r.runId().equals(runId)).toList();
                        send(exchange, 200, mapper.writeValueAsString(reports));
                        return;
                    }
                    case "audit" -> {
                        send(exchange, 200, auditCodec.encode(runTraceService.build(runId, auditPort)));
                        return;
                    }
                    default -> { /* fallthrough */ }
                }
            }
        }
        send(exchange, 404, errorJson("unknown path: " + path));
    }

    private void handlePost(HttpExchange exchange, String path) throws IOException {
        String[] parts = path.split("/");
        String body = readBody(exchange);
        LocalDateTime simulated = simulatedFrom(body);
        Instant real = realFrom(body);

        if (parts.length == 6 && parts[1].equals("api") && parts[2].equals("demo") && parts[3].equals("scenarios")
                && parts[5].equals("start")) {
            ScenarioRun run = scenarioFacade.start(parts[4], simulated, real);
            send(exchange, 200, mapper.writeValueAsString(run));
            return;
        }

        if (parts.length == 6 && parts[1].equals("api") && parts[2].equals("demo") && parts[3].equals("runs")) {
            String runId = parts[4];
            String action = parts[5];
            ScenarioRun result = switch (action) {
                case "pause" -> scenarioFacade.pause(runId, simulated, real);
                case "resume" -> scenarioFacade.resume(runId, simulated, real);
                case "step" -> scenarioFacade.step(runId, simulated, real);
                case "abort" -> scenarioFacade.abort(runId, abortReason(body), simulated, real);
                case "reset" -> scenarioFacade.reset(runId, simulated, real);
                default -> throw new ScenarioException("unknown POST action: " + action);
            };
            send(exchange, 200, mapper.writeValueAsString(result));
            return;
        }

        send(exchange, 404, errorJson("unknown path: " + path));
    }

    private String abortReason(String body) {
        try {
            if (body != null && !body.isBlank()) {
                JsonNode node = mapper.readTree(body);
                if (node.has("reason")) {
                    return node.get("reason").asText();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private LocalDateTime simulatedFrom(String body) {
        try {
            if (body != null && !body.isBlank()) {
                JsonNode node = mapper.readTree(body);
                if (node.has("simulatedNow")) {
                    return LocalDateTime.parse(node.get("simulatedNow").asText());
                }
            }
        } catch (Exception ignored) {
        }
        return DEFAULT_SIMULATED;
    }

    private Instant realFrom(String body) {
        try {
            if (body != null && !body.isBlank()) {
                JsonNode node = mapper.readTree(body);
                if (node.has("realNow")) {
                    return Instant.parse(node.get("realNow").asText());
                }
            }
        } catch (Exception ignored) {
        }
        return DEFAULT_REAL;
    }

    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String errorJson(String message) {
        String safe;
        try {
            safe = mapper.writeValueAsString(message == null ? "" : message);
        } catch (Exception e) {
            safe = "\"\"";
        }
        return "{\"error\":" + safe + "}";
    }
}
