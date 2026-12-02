package com.guicedee.examples.restclient.reusableurls;

import com.google.inject.name.Named;
import com.guicedee.client.Environment;
import com.guicedee.client.IGuiceContext;
import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.rest.client.RestClient;
import com.guicedee.rest.client.annotations.Endpoint;
import com.guicedee.service.registry.ServiceEntry;
import com.guicedee.service.registry.ServiceRegistry;
import com.guicedee.service.registry.ServiceRegistryOptions;
import com.guicedee.service.registry.ServiceStatus;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
@ServiceRegistryOptions(registerSelf = false, healthCheckInterval = 0)
public final class ReusableUrlsExample {
    @Endpoint(url = "/products")
    @Named("catalog-products")
    private RestClient<Void, String> products;

    @Endpoint(url = "/availability")
    @Named("catalog-availability")
    private RestClient<Void, String> availability;

    public static void main(String[] args) throws IOException {
        String baseUrl = Environment.getSystemPropertyOrEnvironment("CATALOG_API_URL", "");
        HttpServer fixture = baseUrl.isBlank() ? startFixture() : null;
        if (fixture != null) {
            baseUrl = "http://127.0.0.1:" + fixture.getAddress().getPort() + "/api";
        }

        try {
            ServiceRegistry.register(
                    new ServiceEntry("example-catalog", baseUrl, "", ServiceStatus.UP, Instant.now(), Map.of()));
            GuiceApplication.run(ReusableUrlsExample.class);

            var example = IGuiceContext.get(ReusableUrlsExample.class);
            String products = example.products.send().await().atMost(Duration.ofSeconds(15));
            String availability = example.availability.send().await().atMost(Duration.ofSeconds(15));
            if (fixture != null && (!"Notebook".equals(products) || !"In stock".equals(availability))) {
                throw new IllegalStateException("The clients did not reach both local catalog endpoints");
            }
            if (!baseUrl.equals(ServiceRegistry.url("example-catalog"))) {
                throw new IllegalStateException("Expected the registered base URL");
            }
            System.out.println("Products: " + products);
            System.out.println("Availability: " + availability);
        } finally {
            try {
                IGuiceContext.instance().destroy();
            } finally {
                ServiceRegistry.unregister("example-catalog");
                if (fixture != null) fixture.stop(0);
            }
        }
        try {
            ServiceRegistry.url("example-catalog");
            throw new IllegalStateException("Expected the catalog registration to be removed");
        } catch (NoSuchElementException expected) {
            System.out.println("Missing service rejected after deregistration");
        }
    }

    private static HttpServer startFixture() throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/products", exchange -> respond(exchange, "Notebook"));
        server.createContext("/api/availability", exchange -> respond(exchange, "In stock"));
        server.start();
        return server;
    }

    private static void respond(HttpExchange exchange, String text) throws IOException {
        try (exchange) {
            byte[] body = text.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
        }
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(ReusableUrlsExample.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(ReusableUrlsExample.class.getPackage());
        }
    }
}
