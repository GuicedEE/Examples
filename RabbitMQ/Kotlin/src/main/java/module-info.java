module com.guicedee.examples.kotlin.rabbitmq {
    requires transitive com.guicedee.examples.kotlin.support;
    requires transitive com.guicedee.rabbit;
    requires com.rabbitmq.client;

    exports com.guicedee.examples.kotlin.rabbitmq;

    opens com.guicedee.examples.kotlin.rabbitmq to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect,
            com.guicedee.rabbit;

    provides com.guicedee.client.services.lifecycle.IGuicePostStartup with
            com.guicedee.examples.kotlin.rabbitmq.RabbitMQLifecycle;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy with
            com.guicedee.examples.kotlin.rabbitmq.RabbitMQLifecycle;
}
