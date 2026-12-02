package com.guicedee.examples.auth.htpasswd;

import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.vertx.auth.htpasswd.HtpasswdAuthenticationProvider;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.ext.web.Router;
import com.guicedee.client.IGuiceContext;
import io.vertx.ext.auth.authentication.AuthenticationProvider;
import io.vertx.ext.web.handler.BasicAuthHandler;

import java.util.Collection;
import java.util.List;
import com.guicedee.guicedinjection.GuiceApplication;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Demonstrates htpasswd authentication with Guiced.
 * <p>
 * Uses Apache-style .htpasswd file for Basic auth.
 * Generate passwords with: {@code htpasswd -m .htpasswd username}
 * <p>
 * Test with:
 * <pre>
 * curl -u admin:password http://localhost:8080/api/secure/home
 * </pre>
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class HtpasswdAuthExample implements VertxRouterConfigurator<HtpasswdAuthExample> {
    public static void main(String[] args) {
        System.setProperty("HTTP_ENABLED", "true");

        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(HtpasswdAuthExample.class);

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("htpasswd Auth example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");
    }

    @Override
    public Router builder(Router router) {
        var authentication = BasicAuthHandler.create(IGuiceContext.get(AuthenticationProvider.class));
        router.route("/api/secure/home").handler(authentication);
        return router;
    }

    @Override
    public Integer sortOrder() {
        return 50;
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(HtpasswdAuthExample.class, SecuredResource.class,
                    HtpasswdAuthenticationProvider.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(HtpasswdAuthExample.class.getPackage());
        }
    }
}
