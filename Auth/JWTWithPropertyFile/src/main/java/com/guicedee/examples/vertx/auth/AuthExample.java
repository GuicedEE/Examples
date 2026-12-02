package com.guicedee.examples.vertx.auth;

import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.vertx.auth.properties.PropertyFileAuthenticationProvider;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.ext.web.Router;
import com.guicedee.vertx.auth.jwt.JwtAuthenticationProvider;
import io.vertx.ext.web.handler.JWTAuthHandler;
import com.guicedee.vertx.auth.properties.PropertyFileAuthorizationProvider;

import java.util.Collection;
import java.util.List;
import com.guicedee.guicedinjection.GuiceApplication;

/**
 * Entry point for the Vert.x Auth example.
 * <p>
 * Demonstrates JWT authentication + property-file authorization
 * with a protected REST endpoint.
 * <p>
 * <strong>To test:</strong>
 * <ol>
 *   <li>POST /api/auth/login with {"username":"tim","password":"mypassword"} → returns JWT token</li>
 *   <li>GET /api/auth/protected with header "Authorization: Bearer &lt;token&gt;" → returns user info</li>
 *   <li>GET /api/auth/admin with header "Authorization: Bearer &lt;token&gt;" → admin-only endpoint</li>
 * </ol>
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class AuthExample implements VertxRouterConfigurator<AuthExample> {
    public static void main(String[] args) {
        String secret = System.getenv("EXAMPLE_JWT_SECRET");
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("Set EXAMPLE_JWT_SECRET to at least 32 characters");
        }

        GuiceApplication.run(AuthExample.class);
        System.out.println("Auth example running on http://localhost:8080");
        System.out.println("  POST /api/auth/login   — get JWT token");
        System.out.println("  GET  /api/auth/me       — protected (any authenticated user)");
        System.out.println("  GET  /api/auth/admin    — admin only (@RolesAllowed)");
    }

    @Override
    public Router builder(Router router) {
        var authentication = JWTAuthHandler.create(JwtAuthenticationProvider.getJwtAuth());
        router.route("/api/auth/me").handler(authentication);
        router.route("/api/auth/admin").handler(authentication).handler(context ->
                PropertyFileAuthorizationProvider.getPropertyFileAuthz().getAuthorizations(context.user())
                        .onSuccess(ignored -> context.next())
                        .onFailure(ignored -> context.fail(403)));
        return router;
    }

    @Override
    public Integer sortOrder() {
        return 50;
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(AuthExample.class, AuthResource.class,
                    JwtAuthenticationProvider.class, PropertyFileAuthenticationProvider.class, PropertyFileAuthorizationProvider.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(AuthExample.class.getPackage());
        }
    }
}
