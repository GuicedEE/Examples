module com.guicedee.examples.kotlin.mailclient.test {
    requires com.guicedee.examples.kotlin.mailclient;
    requires org.junit.jupiter.api;
    requires org.testcontainers;

    opens com.guicedee.examples.kotlin.mailclient.test to
            org.junit.platform.commons;
}
