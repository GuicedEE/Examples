module com.guicedee.examples.auth.oauth2 {
    requires com.guicedee.guicedinjection;
    requires jakarta.annotation;
    requires transitive com.guicedee.rest;
    requires transitive io.vertx.auth.oauth2;

    exports com.guicedee.examples.auth.oauth2;

    opens com.guicedee.examples.auth.oauth2 to
            com.google.guice,
            tools.jackson.databind;

    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.examples.auth.oauth2.OAuth2AuthExample.Discovery;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with
            com.guicedee.examples.auth.oauth2.OAuth2AuthExample;
}
