module com.guicedee.examples.auth.abac {
    requires com.guicedee.guicedinjection;
    requires jakarta.annotation;
    requires transitive com.guicedee.rest;
    requires transitive io.vertx.auth.abac;
    requires transitive io.vertx.auth.jwt;

    exports com.guicedee.examples.auth.abac;

    opens com.guicedee.examples.auth.abac to
            com.google.guice,
            tools.jackson.databind;

    provides com.guicedee.client.services.IGuiceDiscovery with com.guicedee.examples.auth.abac.AbacAuthExample.Discovery;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.guicedee.examples.auth.abac.AbacAuthExample;
}
