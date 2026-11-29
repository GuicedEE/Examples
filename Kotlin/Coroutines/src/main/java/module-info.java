module com.guicedee.examples.kotlin.basic {
    requires com.guicedee.kotlin;
    requires com.guicedee.guicedinjection;
    requires com.guicedee.rest;
    requires java.net.http;

    exports com.guicedee.examples.kotlin.basic;

    opens com.guicedee.examples.kotlin.basic to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect;

    provides com.guicedee.vertx.web.spi.VertxHttpServerConfigurator with
            com.guicedee.examples.kotlin.basic.ServerCapture;
}
