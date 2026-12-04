package com.ecotwins.demo.web;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

class DemoApiHandlerTest {

    private DemoHttpServer server;
    private HttpClient client;
    private int port;

    @BeforeEach
    void setUp() throws Exception {
        server = WebTestSupport.server(0);
        server.start();
        port = server.port();
        client = HttpClient.newHttpClient();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void startPauseResumeStepAbortReset() throws Exception {
        // start
        var start = post("/api/demo/scenarios/SCN-EVALUATION/start", "{}");
        assertEquals(200, start.statusCode(), start.body());
        String runId = extract(start.body(), "runId");
        // GET run (read-only)
        var run = get("/api/demo/runs/" + runId);
        assertEquals(200, run.statusCode());
        // pause
        assertEquals(200, post("/api/demo/runs/" + runId + "/pause", "{}").statusCode());
        // step while paused -> invalid transition
        var pausedStep = post("/api/demo/runs/" + runId + "/step", "{}");
        assertTrue(pausedStep.statusCode() >= 400);
        // resume
        assertEquals(200, post("/api/demo/runs/" + runId + "/resume", "{}").statusCode());
        // step
        assertEquals(200, post("/api/demo/runs/" + runId + "/step", "{}").statusCode());
        // abort
        assertEquals(200, post("/api/demo/runs/" + runId + "/abort", "{\"reason\":\"test\"}").statusCode());
        // abort again -> invalid
        assertTrue(post("/api/demo/runs/" + runId + "/abort", "{}").statusCode() >= 400);
        // reset
        assertEquals(200, post("/api/demo/runs/" + runId + "/reset", "{}").statusCode());
    }

    @Test
    void viewEvaluationAuditEndpoints() throws Exception {
        var start = post("/api/demo/scenarios/SCN-EVALUATION/start", "{}");
        String runId = extract(start.body(), "runId");
        assertEquals(200, get("/api/demo/runs/" + runId + "/view").statusCode());
        assertEquals(200, get("/api/demo/runs/" + runId + "/evaluation").statusCode());
        assertEquals(200, get("/api/demo/runs/" + runId + "/audit").statusCode());
        assertEquals(404, get("/api/demo/runs/UNKNOWN/view").statusCode());
    }

    @Test
    void getRoutesAreReadOnly() throws Exception {
        var start = post("/api/demo/scenarios/SCN-EVALUATION/start", "{}");
        String runId = extract(start.body(), "runId");
        String before = get("/api/demo/runs/" + runId).body();
        get("/api/demo/runs/" + runId + "/view");
        get("/api/demo/runs/" + runId + "/audit");
        String after = get("/api/demo/runs/" + runId).body();
        // GET did not mutate domain state
        assertEquals(extract(before, "nextEventIndex"), extract(after, "nextEventIndex"));
        assertEquals(extract(before, "status"), extract(after, "status"));
    }

    @Test
    void unknownPath404() throws Exception {
        assertEquals(404, get("/api/demo/nope").statusCode());
    }

    private String extract(String json, String key) {
        String marker = "\"" + key + "\":";
        int i = json.indexOf(marker);
        if (i < 0) return null;
        int start = i + marker.length();
        if (json.charAt(start) == '"') {
            int end = json.indexOf('"', start + 1);
            return json.substring(start + 1, end);
        }
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) end++;
        return json.substring(start, end);
    }
}
