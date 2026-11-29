package com.guicedee.examples.openapi.documentmerge;

import com.guicedee.client.IGuiceContext;
import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.service.registry.ServiceEntry;
import com.guicedee.service.registry.ServiceRegistry;
import com.guicedee.service.registry.ServiceRegistryOptions;
import com.guicedee.service.registry.ServiceStatus;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.models.OpenAPI;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
@ServiceRegistryOptions(registerSelf = false, healthCheckInterval = 0)
public final class DocumentMergeExample {
    private static final String HOST = "127.0.0.1";

    public static void main(String[] args) throws IOException {
        HttpServer peers = HttpServer.create(new InetSocketAddress(HOST, 0), 0);
        peers.createContext("/catalog/openapi.json", exchange -> serveSpec(exchange, "/products", "Catalog product"));
        peers.createContext("/inventory/openapi.json", exchange -> serveSpec(exchange, "/stock", "Inventory item"));
        peers.start();

        try {
            registerPeer("demo-catalog", "catalog", peers.getAddress().getPort());
            registerPeer("demo-inventory", "inventory", peers.getAddress().getPort());

            // Guiced's OpenAPI post-startup hook fetches and merges both registered documents.
            GuiceApplication.run(DocumentMergeExample.class);
            OpenAPI merged = IGuiceContext.get(OpenAPI.class);
            if (!merged.getPaths()
                            .keySet()
                            .containsAll(Set.of("/summary", "/demo-catalog/products", "/demo-inventory/stock"))
                    || !merged.getComponents()
                            .getSchemas()
                            .keySet()
                            .containsAll(Set.of("demo-catalog_Item", "demo-inventory_Item"))) {
                throw new IllegalStateException("Expected local and namespaced peer paths and schemas");
            }
            System.out.println(Json31.mapper().writerWithDefaultPrettyPrinter().writeValueAsString(merged));
        } finally {
            try {
                IGuiceContext.instance().destroy();
            } finally {
                ServiceRegistry.unregister("demo-catalog");
                ServiceRegistry.unregister("demo-inventory");
                peers.stop(0);
            }
        }
    }

    private static void registerPeer(String service, String context, int port) {
        String baseUrl = "http://" + HOST + ":" + port + "/" + context;
        ServiceRegistry.register(new ServiceEntry(
                service, baseUrl, "", ServiceStatus.UP, Instant.now(), Map.of("openApiPath", "/openapi.json")));
    }

    private static void serveSpec(HttpExchange exchange, String path, String description) throws IOException {
        String document = """
                {
                  "openapi": "3.1.0",
                  "info": {"title": "%2$s", "version": "1"},
                  "paths": {
                    "%1$s": {"get": {"responses": {"200": {"description": "%2$s"}}}}
                  },
                  "components": {"schemas": {"Item": {"type": "string", "description": "%2$s"}}}
                }
                """.formatted(path, description);
        try (exchange) {
            byte[] body = document.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
        }
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(DocumentMergeExample.class, SummaryResource.class);
        }
    }
}
