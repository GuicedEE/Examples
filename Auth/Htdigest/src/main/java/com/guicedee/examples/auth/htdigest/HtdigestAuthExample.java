package com.guicedee.examples.auth.htdigest;

import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.ext.web.Router;
import com.guicedee.vertx.auth.htdigest.HtdigestAuthenticationProvider;
import com.guicedee.vertx.spi.VertXPreStartup;
import io.vertx.ext.web.handler.DigestAuthHandler;

import java.util.Collection;
import java.util.List;
import com.guicedee.guicedinjection.GuiceApplication;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Demonstrates htdigest (HTTP Digest) authentication with Guiced.
 * <p>
 * Uses Apache-style .htdigest file for Digest auth (more secure than Basic over HTTP).
 * Generate entries with: {@code htdigest -c .htdigest "example-realm" username}
 * <p>
 * Test with:
 * <pre>
 * curl --digest -u admin:password http://localhost:8080/api/secure/home
 * </pre>
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class HtdigestAuthExample implements VertxRouterConfigurator<HtdigestAuthExample> {
    public static void main(String[] args) {
        System.setProperty("HTTP_ENABLED", "true");

        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(HtdigestAuthExample.class);

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("htdigest Auth example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");
    }

    @Override
    public Router builder(Router router) {
        var authentication = DigestAuthHandler.create(
                VertXPreStartup.getVertx(), HtdigestAuthenticationProvider.getHtdigestAuth());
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
            return List.of(HtdigestAuthExample.class, SecuredResource.class,
                    HtdigestAuthenticationProvider.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(HtdigestAuthExample.class.getPackage());
        }
    }
}
