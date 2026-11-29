module com.guicedee.examples.kotlin.restclient.test {
    requires com.guicedee.examples.kotlin.restclient;
    requires org.junit.jupiter.api;

    opens com.guicedee.examples.kotlin.restclient.test to
            org.junit.platform.commons;
}
