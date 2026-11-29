module com.guicedee.examples.kotlin.restclient {
    requires com.guicedee.kotlin.mutiny;
    requires transitive com.guicedee.rest.client;
    requires com.guicedee.guicedinjection;
    requires com.guicedee.rest;
    requires java.net.http;

    exports com.guicedee.examples.kotlin.restclient;

    opens com.guicedee.examples.kotlin.restclient to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect,
            com.guicedee.rest.client;

    provides com.guicedee.vertx.web.spi.VertxHttpServerConfigurator with
            com.guicedee.examples.kotlin.restclient.ServerCapture;
}
