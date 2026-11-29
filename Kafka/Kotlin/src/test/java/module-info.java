module com.guicedee.examples.kotlin.kafka.test {
    requires com.guicedee.examples.kotlin.kafka;
    requires org.junit.jupiter.api;
    requires org.testcontainers;

    opens com.guicedee.examples.kotlin.kafka.test to
            org.junit.platform.commons;
}
