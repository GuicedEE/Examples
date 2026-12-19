module com.guicedee.examples.auth.properties {
    requires com.guicedee.guicedinjection;
    requires jakarta.annotation;
    requires transitive com.guicedee.rest;
    requires transitive io.vertx.auth.properties;

    exports com.guicedee.examples.auth.properties;

    opens com.guicedee.examples.auth.properties to
            com.google.guice,
            tools.jackson.databind;

    provides com.guicedee.client.services.IGuiceDiscovery with com.guicedee.examples.auth.properties.PropertyFileAuthExample.Discovery;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.guicedee.examples.auth.properties.PropertyFileAuthExample;
}
