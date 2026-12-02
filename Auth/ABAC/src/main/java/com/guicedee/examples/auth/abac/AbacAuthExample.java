package com.guicedee.examples.auth.abac;

import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.vertx.auth.abac.AbacAuthorizationProvider;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.ext.web.Router;
import com.guicedee.vertx.auth.jwt.JwtAuthenticationProvider;
import io.vertx.ext.web.handler.JWTAuthHandler;

import java.util.Collection;
import java.util.List;
import com.guicedee.guicedinjection.GuiceApplication;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Demonstrates ABAC (Attribute-Based Access Control) authorization with Guiced.
 * <p>
 * ABAC provides AuthZ only — this example pairs it with JWT for AuthN.
 * Policies are defined inline in the {@code @AbacOptions} annotation on the package-info.
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class AbacAuthExample implements VertxRouterConfigurator<AbacAuthExample> {
    public static void main(String[] args) {
        String secret = System.getenv("EXAMPLE_JWT_SECRET");
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("Set EXAMPLE_JWT_SECRET to at least 32 characters");
        }

        System.setProperty("HTTP_ENABLED", "true");

        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(AbacAuthExample.class);

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("ABAC Auth example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");
    }

    @Override
    public Router builder(Router router) {
        var authentication = JWTAuthHandler.create(JwtAuthenticationProvider.getJwtAuth());
        router.route("/api/resources").handler(authentication);
        router.route("/api/resources/*").handler(authentication);
        return router;
    }

    @Override
    public Integer sortOrder() {
        return 50;
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(AbacAuthExample.class, SecuredResource.class,
                    JwtAuthenticationProvider.class, AbacAuthorizationProvider.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(AbacAuthExample.class.getPackage());
        }
    }
}
