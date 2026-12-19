module com.guicedee.examples.vertx.auth {
    requires com.guicedee.guicedinjection;
    requires jakarta.annotation;
    requires transitive com.guicedee.rest;
    requires transitive io.vertx.auth.jwt;
    requires transitive io.vertx.auth.properties;

    exports com.guicedee.examples.vertx.auth;

    opens com.guicedee.examples.vertx.auth to
            com.google.guice,
            tools.jackson.databind;

    provides com.guicedee.client.services.IGuiceDiscovery with com.guicedee.examples.vertx.auth.AuthExample.Discovery;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.guicedee.examples.vertx.auth.AuthExample;
}
