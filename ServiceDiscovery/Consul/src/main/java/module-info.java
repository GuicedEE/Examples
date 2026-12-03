module com.guicedee.examples.servicediscovery {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.vertx.web;
    requires com.guicedee.health;
    requires com.guicedee.consul.resolver;
    requires com.guicedee.service.registry;
    requires com.guicedee.runtime.autoconfigure;
    requires tools.jackson.databind;

    opens com.guicedee.examples.servicediscovery to
            com.google.guice;

    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with
            com.guicedee.examples.servicediscovery.DiscoveryExample;
}
