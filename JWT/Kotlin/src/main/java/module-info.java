module com.guicedee.examples.kotlin.jwt {
    requires transitive com.guicedee.examples.kotlin.metricssupport;
    requires transitive com.guicedee.microprofile.jwt;
    requires transitive com.guicedee.openapi;
    requires transitive com.guicedee.swaggerui;

    exports com.guicedee.examples.kotlin.jwt;

    opens com.guicedee.examples.kotlin.jwt to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect;

    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with
            com.guicedee.examples.kotlin.jwt.JwtRoutes;
}
