module com.guicedee.examples.vertx.basic {
    requires transitive com.guicedee.guicedinjection;
    requires com.guicedee.jsonrepresentation;

    exports com.guicedee.examples.vertx.basic;

    opens com.guicedee.examples.vertx.basic to
            com.google.guice,
            com.guicedee.vertx,
            tools.jackson.databind;
}
