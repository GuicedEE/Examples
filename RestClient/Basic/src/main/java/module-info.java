module com.guicedee.examples.restclient.basic {
    requires com.guicedee.guicedinjection;
    requires transitive com.guicedee.rest.client;
    requires jdk.httpserver;

    exports com.guicedee.examples.restclient.basic;

    opens com.guicedee.examples.restclient.basic to
            com.google.guice,
            com.guicedee.rest.client,
            tools.jackson.databind;
}
