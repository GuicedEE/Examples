module com.guicedee.examples.auth.htdigest {
    requires com.guicedee.guicedinjection;
    requires jakarta.annotation;
    requires transitive com.guicedee.rest;
    requires transitive io.vertx.auth.htdigest;

    exports com.guicedee.examples.auth.htdigest;

    opens com.guicedee.examples.auth.htdigest to
            com.google.guice,
            tools.jackson.databind;

    provides com.guicedee.client.services.IGuiceDiscovery with com.guicedee.examples.auth.htdigest.HtdigestAuthExample.Discovery;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.guicedee.examples.auth.htdigest.HtdigestAuthExample;
}
