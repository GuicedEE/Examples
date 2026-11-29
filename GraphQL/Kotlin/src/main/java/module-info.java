module com.guicedee.examples.kotlin.graphql {
    requires transitive com.guicedee.examples.kotlin.metricssupport;
    requires transitive com.guicedee.vertx.graphql;

    exports com.guicedee.examples.kotlin.graphql;

    opens com.guicedee.examples.kotlin.graphql to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect,
            com.graphqljava;

    provides com.guicedee.vertx.graphql.services.IGraphQLSchemaProvider with
            com.guicedee.examples.kotlin.graphql.BookSchema;
    provides com.guicedee.vertx.graphql.services.IGraphQLDataLoaderProvider with
            com.guicedee.examples.kotlin.graphql.AuthorLoaders;
}
