module com.guicedee.examples.kotlin.rabbitmq.test {
    requires com.guicedee.examples.kotlin.rabbitmq;
    requires org.junit.jupiter.api;
    requires org.testcontainers;

    opens com.guicedee.examples.kotlin.rabbitmq.test to
            org.junit.platform.commons;
}
