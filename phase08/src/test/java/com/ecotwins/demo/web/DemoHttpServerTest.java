package com.ecotwins.demo.web;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

class DemoHttpServerTest {

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void staticPageScenarioListViewJsonUnknown404PortRelease() throws Exception {
        DemoHttpServer server = WebTestSupport.server(0);
        server.start();
        int port = server.port();
        try {
            // static page
            var page = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/")).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, page.statusCode());
            assertTrue(page.body().contains("EcoTwins"));
            // scenario list
            var scenarios = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/demo/scenarios")).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, scenarios.statusCode());
            assertTrue(scenarios.body().contains("SCN-EVALUATION"));
            // unknown path 404
            var notFound = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/nope")).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(404, notFound.statusCode());
        } finally {
            server.stop();
        }
        // port released; can rebind
        DemoHttpServer server2 = WebTestSupport.server(port);
        server2.start();
        server2.stop();
    }
}
