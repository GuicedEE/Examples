package com.guicedee.examples.auth.jwt;

import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.vertx.auth.jwt.JwtAuthorizationProvider;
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
 * Demonstrates JWT authentication with Guiced.
 * <p>
 * Starts the application with Vert.x HTTP server and JWT auth configured
 * via the {@code @JwtAuthOptions} annotation on the package-info.
 * <p>
 * Test with:
 * <pre>
 * # Generate a token (implementation-specific) then:
 * curl -H "Authorization: Bearer &lt;token&gt;" http://localhost:8080/api/secure/public
 * curl -H "Authorization: Bearer &lt;token&gt;" http://localhost:8080/api/secure/admin
 * </pre>
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class JwtAuthExample implements VertxRouterConfigurator<JwtAuthExample> {
    public static void main(String[] args) {
        String secret = System.getenv("EXAMPLE_JWT_SECRET");
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("Set EXAMPLE_JWT_SECRET to at least 32 characters");
        }

        System.setProperty("HTTP_ENABLED", "true");

        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(JwtAuthExample.class);

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("JWT Auth example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");
    }

    @Override
    public Router builder(Router router) {
        var authentication = JWTAuthHandler.create(JwtAuthenticationProvider.getJwtAuth());
        router.route("/api/secure/admin").handler(authentication);
        return router;
    }

    @Override
    public Integer sortOrder() {
        return 50;
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(JwtAuthExample.class, SecuredResource.class,
                    JwtAuthenticationProvider.class, JwtAuthorizationProvider.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(JwtAuthExample.class.getPackage());
        }
    }
}
