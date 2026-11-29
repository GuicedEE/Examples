module com.guicedee.examples.kotlin.persistence {
    requires com.guicedee.kotlin.mutiny;
    requires com.guicedee.persistence;
    requires io.vertx.sql.client.pg;
    requires com.ongres.scram.client;
    requires com.guicedee.guicedinjection;
    requires com.guicedee.rest;
    requires java.net.http;

    exports com.guicedee.examples.kotlin.persistence;

    opens com.guicedee.examples.kotlin.persistence to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect,
            org.hibernate.orm.core,
            org.hibernate.reactive;

    provides com.guicedee.vertx.web.spi.VertxHttpServerConfigurator with
            com.guicedee.examples.kotlin.persistence.ServerCapture;
    provides com.guicedee.client.services.lifecycle.IGuiceModule with
            com.guicedee.examples.kotlin.persistence.ExampleDatabaseModule;
    provides com.guicedee.client.services.lifecycle.IGuicePostStartup with
            com.guicedee.examples.kotlin.persistence.ExampleDatabaseModule;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy with
            com.guicedee.examples.kotlin.persistence.ExampleDatabaseModule;
}
