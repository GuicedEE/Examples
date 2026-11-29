module com.guicedee.examples.kotlin.graphql.test {
    requires com.guicedee.examples.kotlin.graphql;
    requires org.junit.jupiter.api;

    opens com.guicedee.examples.kotlin.graphql.test to
            org.junit.platform.commons;
}
