module com.guicedee.examples.metrics.basic {
    requires com.guicedee.guicedinjection;
    requires transitive com.guicedee.metrics;
    requires com.guicedee.vertx.web;

    exports com.guicedee.examples.metrics.basic;

    opens com.guicedee.examples.metrics.basic to
            com.google.guice;
}
