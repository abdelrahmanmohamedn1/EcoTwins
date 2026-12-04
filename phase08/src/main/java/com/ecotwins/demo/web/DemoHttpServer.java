package com.ecotwins.demo.web;

import com.ecotwins.demo.audit.IntegrationAuditPort;
import com.ecotwins.demo.evaluation.EvaluationFacade;
import com.ecotwins.demo.scenario.ScenarioFacade;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * JDK built-in {@link HttpServer} read-only dashboard. {@code start()}, {@code stop()},
 * {@code port()}. Serves {@code GET /} from the static page + JSON endpoints.
 */
public final class DemoHttpServer {

    private final int port;
    private final DemoApiHandler apiHandler;
    private final Path dashboardHtml;
    private final Path dashboardJs;
    private HttpServer server;

    public DemoHttpServer(int port, ScenarioFacade scenarioFacade, EvaluationFacade evaluationFacade,
                          IntegrationAuditPort auditPort, Path dashboardHtml, Path dashboardJs) {
        this.port = port;
        this.dashboardHtml = dashboardHtml;
        this.dashboardJs = dashboardJs;
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS);
        this.apiHandler = new DemoApiHandler(scenarioFacade, evaluationFacade, auditPort, mapper);
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        // static page
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            try {
                // API routes (incl. POST mutations) delegate to apiHandler before static/GET checks
                if (path.startsWith("/api/")) {
                    apiHandler.handle(exchange);
                    return;
                }
                if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                    respond(exchange, 405, "text/plain", "method not allowed".getBytes(StandardCharsets.UTF_8));
                    return;
                }
                if (path.equals("/") || path.equals("/index.html") || path.equals("/ecotwins-dashboard.html")) {
                    respond(exchange, 200, "text/html; charset=utf-8", readStatic(dashboardHtml, FALLBACK_HTML));
                    return;
                }
                if (path.equals("/ecotwins-dashboard.js")) {
                    respond(exchange, 200, "application/javascript; charset=utf-8", readStatic(dashboardJs, FALLBACK_JS));
                    return;
                }
                if (path.startsWith("/api/")) {
                    apiHandler.handle(exchange);
                    return;
                }
                respond(exchange, 404, "text/plain", "not found".getBytes(StandardCharsets.UTF_8));
            } finally {
                // apiHandler closes exchange for /api; close others
                if (!path.startsWith("/api/")) {
                    exchange.close();
                }
            }
        });
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public int port() {
        return server == null ? port : server.getAddress().getPort();
    }

    private byte[] readStatic(Path p, byte[] fallback) {
        try {
            if (p != null && Files.exists(p)) {
                return Files.readAllBytes(p);
            }
        } catch (IOException ignored) {
        }
        return fallback;
    }

    private void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }

    private static final byte[] FALLBACK_HTML = ("<!DOCTYPE html><html><head><meta charset=\"utf-8\">"
            + "<title>EcoTwins Dashboard</title></head><body><h1>EcoTwins Integrated Dashboard</h1>"
            + "<p>SIMULATED / ESTIMATE / STALE / UNAVAILABLE</p>"
            + "<script src=\"/ecotwins-dashboard.js\"></script></body></html>").getBytes(StandardCharsets.UTF_8);
    private static final byte[] FALLBACK_JS = "// EcoTwins dashboard (read-only)".getBytes(StandardCharsets.UTF_8);
}
