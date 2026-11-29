module com.guicedee.examples.restclient.reusableurls {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.rest.client;
    requires com.guicedee.service.registry;
    requires io.smallrye.mutiny;
    requires jdk.httpserver;

    exports com.guicedee.examples.restclient.reusableurls;

    opens com.guicedee.examples.restclient.reusableurls to
            com.google.guice,
            com.guicedee.rest.client;

    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.examples.restclient.reusableurls.ReusableUrlsExample.Discovery;
}
