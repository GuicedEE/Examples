package com.guicedee.examples.servicediscovery;

import com.guicedee.client.Environment;
import com.guicedee.consul.ConsulOptions;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.runtime.autoconfigure.CloudRuntimeOptions;
import com.guicedee.service.registry.RegisteredService;
import com.guicedee.service.registry.ServiceRegistry;
import com.guicedee.vertx.servicediscovery.ServiceResolverOptions;
import com.guicedee.vertx.servicediscovery.ServiceResolverRegistry;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.http.RequestOptions;
import io.vertx.ext.web.Router;
import io.vertx.serviceresolver.ServiceAddress;

@CloudRuntimeOptions
@RegisteredService(name = "discovery-example", url = "http://127.0.0.1:${HTTP_PORT}")
@ConsulOptions(
        registerService = true,
        serviceName = "discovery-example",
        servicePort = 8080,
        serviceAddress = "127.0.0.1",
        healthInterval = "2s")
@ServiceResolverOptions(value = "example", type = "consul")
public final class DiscoveryExample implements VertxRouterConfigurator<DiscoveryExample> {
    public static void main(String[] args) {
        String port = Environment.getSystemPropertyOrEnvironment("HTTP_PORT", "8080");
        System.setProperty("HTTP_ENABLED", "true");
        System.setProperty("HTTP_PORT", port);
        System.setProperty("HTTP_HOST", "127.0.0.1");
        System.setProperty("CONSUL_SERVICE_PORT", port);
        GuiceApplication.run(DiscoveryExample.class);
    }

    @Override
    public Router builder(Router router) {
        router.get("/hello").handler(ctx -> ctx.end("Hello from a Consul-discovered service!"));
        router.get("/registry").handler(ctx -> ctx.end(ServiceRegistry.url("discovery-example")));
        router.get("/discover").handler(ctx -> {
            var client = ctx.vertx()
                    .httpClientBuilder()
                    .withAddressResolver(ServiceResolverRegistry.resolveForClass(DiscoveryExample.class))
                    .build();
            var request = new RequestOptions()
                    .setMethod(HttpMethod.GET)
                    .setURI("/hello")
                    .setServer(ServiceAddress.of("discovery-example"))
                    .setTimeout(5000)
                    .putHeader(HttpHeaders.HOST, "discovery-example");
            client.request(request)
                    .compose(outbound -> outbound.send())
                    .compose(response -> response.body())
                    .onSuccess(ctx::end)
                    .onFailure(failure -> ctx.fail(502, failure))
                    .onComplete(ignored -> client.close());
        });
        return router;
    }
}
