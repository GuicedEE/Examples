package com.guicedee.examples.restclient.basic;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.rest.client.annotations.Endpoint;
import com.guicedee.rest.client.RestClient;
import com.guicedee.rest.client.RestClientException;
import com.google.inject.name.Named;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Map;

/**
 * Demonstrates the annotation-driven REST client using @Endpoint and RestClient.
 * Calls an external API using the Vert.x WebClient under the hood.
 */
public class RestClientExample {
    @Endpoint(url = "https://jsonplaceholder.typicode.com/posts/1", method = "GET")
    @Named("get-post")
    private RestClient<Void, PostResponse> getPostClient;

    public static void main(String[] args) throws IOException {
        boolean verify = Arrays.asList(args).contains("--verify");
        HttpServer fixture = verify ? startFixture() : null;
        System.setProperty("HTTP_ENABLED", Boolean.toString(!verify));
        if (fixture != null) {
            System.setProperty("REST_CLIENT_URL_get-post",
                    "http://127.0.0.1:" + fixture.getAddress().getPort() + "/posts/1");
        }

        try {
            GuiceApplication.run(RestClientExample.class);
            var client = IGuiceContext.get(RestClientExample.class).getPostClient;
            var post = client.send().await().atMost(Duration.ofSeconds(10));
            System.out.println("Received: " + post);
            if (verify) {
                if (!Long.valueOf(1).equals(post.getId()) || !"Fixture post".equals(post.getTitle())) {
                    throw new IllegalStateException("Unexpected post from the local test endpoint");
                }
                verifyFailure(client);
            }
        } finally {
            try {
                IGuiceContext.instance().destroy();
            } finally {
                if (fixture != null) fixture.stop(0);
            }
        }
        if (verify) System.out.println("REST_CLIENT_BASIC_OK");
    }

    private static void verifyFailure(RestClient<Void, PostResponse> client) {
        try {
            client.send(null, Map.of(), Map.of("fail", "true")).await().atMost(Duration.ofSeconds(10));
            throw new IllegalStateException("Expected the fixture to reject the request");
        } catch (RestClientException expected) {
            if (expected.getStatusCode() != 503 || !"test service unavailable".equals(expected.getResponseBody())) {
                throw expected;
            }
        }
    }

    private static HttpServer startFixture() throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/posts/1", exchange -> {
            try (exchange) {
                boolean fail = "fail=true".equals(exchange.getRequestURI().getQuery());
                String response = fail ? "test service unavailable"
                        : """
                        {"id":1,"title":"Fixture post","body":"Disposable response","userId":42}
                        """;
                byte[] body = response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", fail ? "text/plain" : "application/json");
                exchange.sendResponseHeaders(fail ? 503 : 200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        return server;
    }
}
