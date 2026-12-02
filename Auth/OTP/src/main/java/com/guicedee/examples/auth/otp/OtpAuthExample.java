package com.guicedee.examples.auth.otp;

import com.guicedee.client.IGuiceContext;
import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.vertx.auth.otp.OtpAuthenticationProvider;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.ext.auth.authentication.AuthenticationProvider;
import io.vertx.ext.auth.otp.OtpCredentials;
import io.vertx.ext.web.Router;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;

/**
 * Demonstrates OTP (TOTP) authentication with Guiced.
 * <p>
 * OTP requires an {@code IOtpAuthenticatorService} SPI for storage —
 * see {@link InMemoryOtpService} for the example implementation.
 * <p>
 * In production, use a database-backed implementation and register users
 * with a QR code enrollment flow.
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class OtpAuthExample implements VertxRouterConfigurator<OtpAuthExample> {
    public static void main(String[] args) {
        System.setProperty("HTTP_ENABLED", "true");

        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(OtpAuthExample.class);

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("OTP Auth example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");
    }

    @Override
    public Router builder(Router router) {
        var provider = IGuiceContext.get(AuthenticationProvider.class);
        router.get("/api/secure/dashboard").handler(context -> {
            String code = context.request().getHeader("X-OTP-Code");
            if (code == null || !code.matches("[0-9]{6}")) {
                context.fail(401);
                return;
            }
            provider.authenticate(new OtpCredentials("fixture", code))
                    .onSuccess(ignored -> context.next())
                    .onFailure(ignored -> context.fail(401));
        });
        return router;
    }

    @Override
    public Integer sortOrder() {
        return 50;
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(OtpAuthExample.class, SecuredResource.class, OtpAuthenticationProvider.class);
        }

        @Override
        public Collection<Package> packages() {
            return List.of(OtpAuthExample.class.getPackage());
        }
    }
}
