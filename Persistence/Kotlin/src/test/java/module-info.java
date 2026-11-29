module com.guicedee.examples.kotlin.persistence.test {
    requires com.guicedee.examples.kotlin.persistence;
    requires org.junit.jupiter.api;
    requires org.testcontainers;
    requires java.sql;
    requires org.postgresql.jdbc;

    opens com.guicedee.examples.kotlin.persistence.test to
            org.junit.platform.commons;
}
