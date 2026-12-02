package com.guicedee.examples.auth.properties;

import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.vertx.auth.properties.PropertyFileAuthenticationProvider;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.ext.web.Router;
import com.guicedee.client.IGuiceContext;
import io.vertx.ext.auth.authentication.AuthenticationProvider;
import io.vertx.ext.web.handler.BasicAuthHandler;
import com.guicedee.vertx.auth.properties.PropertyFileAuthorizationProvider;

import java.util.Collection;
import java.util.List;
import com.guicedee.guicedinjection.GuiceApplication;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Demonstrates Property File authentication with Guiced.
 * <p>
 * Users and roles are loaded from {@code auth.properties} (Apache Shiro format).
 * This is the simplest auth provider — no external services required.
 * <p>
 * Test with Basic auth:
 * <pre>
 * curl -u admin:admin123 http://localhost:8080/api/secure/public
 * curl -u admin:admin123 http://localhost:8080/api/secure/admin
 * curl -u alice:password1 http://localhost:8080/api/secure/dev
 * curl -u bob:password2 http://localhost:8080/api/secure/admin   # 403 Forbidden
 * </pre>
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class PropertyFileAuthExample implements VertxRouterConfigurator<PropertyFileAuthExample> {
    public static void main(String[] args) {
        System.setProperty("HTTP_ENABLED", "true");

        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(PropertyFileAuthExample.class);

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println(
                "Property File Auth example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");
    }

    @Override
    public Router builder(Router router) {
        var authentication = BasicAuthHandler.create(IGuiceContext.get(AuthenticationProvider.class));
        router.route("/api/secure/*").handler(authentication).handler(context ->
            PropertyFileAuthorizationProvider.getPropertyFileAuthz().getAuthorizations(context.user())
                    .onSuccess(ignored -> context.next())
                    .onFailure(context::fail));
        return router;
    }

    @Override
    public Integer sortOrder() {
        return 50;
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(PropertyFileAuthExample.class, SecuredResource.class,
                    PropertyFileAuthenticationProvider.class, PropertyFileAuthorizationProvider.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(PropertyFileAuthExample.class.getPackage());
        }
    }
}
