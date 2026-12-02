package com.guicedee.examples.auth.ldap;

import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.vertx.auth.ldap.LdapAuthenticationProvider;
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
 * Demonstrates LDAP authentication with Guiced.
 * <p>
 * Requires a running LDAP server. Configure via environment variables:
 * <pre>
 * export LDAP_URL=ldap://localhost:389
 * </pre>
 * <p>
 * The authentication query binds as {@code uid={username},ou=users,dc=example,dc=com}.
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class LdapAuthExample implements VertxRouterConfigurator<LdapAuthExample> {
    public static void main(String[] args) {
        System.setProperty("HTTP_ENABLED", "true");

        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(LdapAuthExample.class);

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("LDAP Auth example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");
    }

    @Override
    public Router builder(Router router) {
        var authentication = BasicAuthHandler.create(IGuiceContext.get(AuthenticationProvider.class));
        router.route("/api/secure/profile").handler(authentication);
        return router;
    }

    @Override
    public Integer sortOrder() {
        return 50;
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(LdapAuthExample.class, SecuredResource.class,
                    LdapAuthenticationProvider.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(LdapAuthExample.class.getPackage());
        }
    }
}
