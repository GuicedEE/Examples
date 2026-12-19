module com.guicedee.examples.auth.jwt {
    requires com.guicedee.guicedinjection;
    requires jakarta.annotation;
    requires transitive com.guicedee.rest;
    requires transitive io.vertx.auth.jwt;

    exports com.guicedee.examples.auth.jwt;

    opens com.guicedee.examples.auth.jwt to
            com.google.guice,
            tools.jackson.databind;

    provides com.guicedee.client.services.IGuiceDiscovery with com.guicedee.examples.auth.jwt.JwtAuthExample.Discovery;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.guicedee.examples.auth.jwt.JwtAuthExample;
}
