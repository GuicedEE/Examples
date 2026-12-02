module com.guicedee.examples.health.basic {
    requires com.guicedee.guicedinjection;
    requires transitive com.guicedee.health;
    requires tools.jackson.databind;

    exports com.guicedee.examples.health.basic;

    opens com.guicedee.examples.health.basic to
            com.google.guice;
}
