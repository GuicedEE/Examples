module com.guicedee.examples.web.basic {
    requires com.guicedee.guicedinjection;
    requires transitive com.guicedee.vertx.web;

    exports com.guicedee.examples.web.basic;

    opens com.guicedee.examples.web.basic to
            com.google.guice;

    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with
            com.guicedee.examples.web.basic.CustomRouteConfigurator;
}
