module com.guicedee.examples.auth.otp {
    requires com.guicedee.guicedinjection;
    requires jakarta.annotation;
    requires transitive com.guicedee.rest;
    requires transitive io.vertx.auth.otp;

    exports com.guicedee.examples.auth.otp;

    opens com.guicedee.examples.auth.otp to
            com.google.guice,
            tools.jackson.databind;

    provides com.guicedee.vertx.auth.otp.IOtpAuthenticatorService with
            com.guicedee.examples.auth.otp.InMemoryOtpService;
    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.examples.auth.otp.OtpAuthExample.Discovery;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with
            com.guicedee.examples.auth.otp.OtpAuthExample;
}
