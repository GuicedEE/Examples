module com.guicedee.examples.kotlin.support {
    requires transitive com.guicedee.kotlin.mutiny;
    requires transitive com.guicedee.microprofile.config;
    requires transitive com.guicedee.health;
    requires transitive com.guicedee.telemetry;
    requires transitive com.guicedee.rest;
    requires transitive java.net.http;

    exports com.guicedee.examples.kotlin.support;

    opens com.guicedee.examples.kotlin.support to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect;

    provides com.guicedee.vertx.web.spi.VertxHttpServerConfigurator with
            com.guicedee.examples.kotlin.support.ServerCapture;
}
