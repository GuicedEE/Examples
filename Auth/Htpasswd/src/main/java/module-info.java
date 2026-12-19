module com.guicedee.examples.auth.htpasswd {
    requires com.guicedee.guicedinjection;
    requires jakarta.annotation;
    requires transitive com.guicedee.rest;
    requires transitive io.vertx.auth.htpasswd;

    exports com.guicedee.examples.auth.htpasswd;

    opens com.guicedee.examples.auth.htpasswd to
            com.google.guice,
            tools.jackson.databind;

    provides com.guicedee.client.services.IGuiceDiscovery with com.guicedee.examples.auth.htpasswd.HtpasswdAuthExample.Discovery;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.guicedee.examples.auth.htpasswd.HtpasswdAuthExample;
}
