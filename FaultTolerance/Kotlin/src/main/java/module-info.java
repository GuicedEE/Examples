module com.guicedee.examples.kotlin.faulttolerance {
    requires transitive com.guicedee.examples.kotlin.metricssupport;
    requires transitive com.guicedee.faulttolerance;
    requires transitive com.guicedee.rest.client;

    exports com.guicedee.examples.kotlin.faulttolerance;

    opens com.guicedee.examples.kotlin.faulttolerance to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect;
}
