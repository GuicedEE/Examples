package com.guicedee.examples.auth.oauth2;

import com.guicedee.client.Environment;
import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.vertx.auth.oauth2.OAuth2AuthenticationProvider;
import com.guicedee.vertx.spi.VertXPreStartup;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.OAuth2AuthHandler;
import io.vertx.ext.web.handler.SessionHandler;
import io.vertx.ext.web.sstore.LocalSessionStore;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;

/**
 * Demonstrates OAuth2/OIDC authentication with Guiced.
 * <p>
 * Configure your OAuth2 provider credentials via environment variables:
 * <pre>
 * export OAUTH2_CLIENT_ID=your-client-id
 * export OAUTH2_CLIENT_SECRET=your-client-secret
 * export OAUTH2_SITE=https://accounts.google.com
 * </pre>
 * <p>
 * The callback URL will be available at {@code http://localhost:8080/callback}.
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class OAuth2AuthExample implements VertxRouterConfigurator<OAuth2AuthExample> {
    public static void main(String[] args) {
        System.setProperty("HTTP_ENABLED", "true");

        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(OAuth2AuthExample.class);

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("OAuth2 Auth example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");
    }

    @Override
    public Router builder(Router router) {
        String callback = Environment.getSystemPropertyOrEnvironment("OAUTH2_REDIRECT_URI",
                "http://localhost:8080/callback");
        var vertx = VertXPreStartup.getVertx();
        router.route().handler(SessionHandler.create(LocalSessionStore.create(vertx))
                .setCookieHttpOnlyFlag(true)
                .setCookieSecureFlag("https".equals(URI.create(callback).getScheme())));
        var authentication = OAuth2AuthHandler.create(vertx, OAuth2AuthenticationProvider.getOauth2Auth(), callback)
                .withScopes(List.of("openid", "profile"));
        authentication.setupCallback(router.get(URI.create(callback).getPath()));
        router.route("/api/secure/*").handler(authentication);
        return router;
    }

    @Override
    public Integer sortOrder() {
        return 50;
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(OAuth2AuthExample.class, SecuredResource.class, OAuth2AuthenticationProvider.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(OAuth2AuthExample.class.getPackage());
        }
    }
}
