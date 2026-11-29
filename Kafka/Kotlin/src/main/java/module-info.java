module com.guicedee.examples.kotlin.kafka {
    requires transitive com.guicedee.examples.kotlin.support;
    requires transitive com.guicedee.kafka;

    exports com.guicedee.examples.kotlin.kafka;

    opens com.guicedee.examples.kotlin.kafka to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect,
            com.guicedee.kafka;

    provides com.guicedee.client.services.lifecycle.IGuicePostStartup with
            com.guicedee.examples.kotlin.kafka.KafkaLifecycle;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy with
            com.guicedee.examples.kotlin.kafka.KafkaLifecycle;
}
