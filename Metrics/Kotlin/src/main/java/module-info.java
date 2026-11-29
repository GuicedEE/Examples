module com.guicedee.examples.kotlin.metricssupport {
    requires transitive com.guicedee.examples.kotlin.support;
    requires transitive com.guicedee.metrics;
    requires transitive com.codahale.metrics;

    exports com.guicedee.examples.kotlin.metricssupport;

    opens com.guicedee.examples.kotlin.metricssupport to
            com.google.guice,
            com.guicedee.vertx,
            tools.jackson.databind;

    provides com.guicedee.client.services.lifecycle.IGuicePostStartup with
            com.guicedee.examples.kotlin.metricssupport.MetricsLifecycle;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy with
            com.guicedee.examples.kotlin.metricssupport.MetricsLifecycle;
}
