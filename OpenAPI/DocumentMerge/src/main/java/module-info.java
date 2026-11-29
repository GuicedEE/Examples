module com.guicedee.examples.openapi.documentmerge {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.openapi;
    requires com.guicedee.rest;
    requires com.guicedee.service.registry;
    requires jdk.httpserver;

    exports com.guicedee.examples.openapi.documentmerge;

    opens com.guicedee.examples.openapi.documentmerge to
            com.google.guice,
            com.guicedee.rest,
            tools.jackson.databind;

    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.examples.openapi.documentmerge.DocumentMergeExample.Discovery;
}
