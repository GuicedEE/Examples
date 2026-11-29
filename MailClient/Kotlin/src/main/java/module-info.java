module com.guicedee.examples.kotlin.mailclient {
    requires transitive com.guicedee.examples.kotlin.support;
    requires transitive com.guicedee.mailclient;

    exports com.guicedee.examples.kotlin.mailclient;

    opens com.guicedee.examples.kotlin.mailclient to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect,
            com.guicedee.mailclient;

    provides com.guicedee.client.services.lifecycle.IGuicePostStartup with
            com.guicedee.examples.kotlin.mailclient.MailClientLifecycle;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy with
            com.guicedee.examples.kotlin.mailclient.MailClientLifecycle;
}
