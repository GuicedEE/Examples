package com.guicedee.examples.mcp.http;

import com.guicedee.mcp.runtime.McpConfig;
import com.guicedee.mcp.runtime.McpRuntime;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public final class McpHttpExample {
    public static void main(String[] args) throws Exception {
        var config = McpConfig.fromEnvironment(Map.of(
                "MCP_TRANSPORT_MODE", "http",
                "MCP_HTTP_HOST", "127.0.0.1",
                "MCP_HTTP_ALLOWED_HOSTS", "127.0.0.1",
                "MCP_HTTP_PORT", "0"));
        var runtime = new McpRuntime(config);
        var mapper = new ObjectMapper();
        try (var client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5)).build()) {
            runtime.start();
            var endpoint = URI.create("http://127.0.0.1:" + runtime.httpPort() + "/mcp");
            var initialize = post(client, endpoint, null, """
                    {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25"}}
                    """);
            expect(200, initialize);
            var session = initialize.headers().firstValue("Mcp-Session-Id").orElseThrow();
            try {
                expect(202, post(client, endpoint, session, """
                        {"jsonrpc":"2.0","method":"notifications/initialized","params":{}}
                        """));
                var echo = post(client, endpoint, session, """
                        {"jsonrpc":"2.0","id":2,"method":"tools/call",
                         "params":{"name":"echo","arguments":{"message":"Hello from Guiced MCP"}}}
                        """);
                expect(200, echo);
                var message = mapper.readTree(echo.body()).at("/result/content/0/text").asText();
                if (!"Hello from Guiced MCP".equals(message)) {
                    throw new IllegalStateException("Unexpected echo response: " + echo.body());
                }
                var invalid = post(client, endpoint, session, """
                        {"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"echo","arguments":{}}}
                        """);
                if (mapper.readTree(invalid.body()).at("/error/code").asInt() != -32602) {
                    throw new IllegalStateException("Expected invalid-params response: " + invalid.body());
                }
            } finally {
                expect(204, client.send(HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(5))
                        .header("Mcp-Session-Id", session).DELETE().build(), HttpResponse.BodyHandlers.ofString()));
            }
        } finally {
            runtime.stop();
        }
        System.out.println("MCP_HTTP_OK");
    }

    private static HttpResponse<String> post(HttpClient client, URI endpoint, String session, String json)
            throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (session != null) {
            request.header("Mcp-Session-Id", session);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void expect(int status, HttpResponse<String> response) {
        if (response.statusCode() != status) {
            throw new IllegalStateException("Expected HTTP " + status + ", got " + response.statusCode()
                    + ": " + response.body());
        }
    }
}
