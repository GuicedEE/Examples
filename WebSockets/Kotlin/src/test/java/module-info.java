module com.guicedee.examples.kotlin.websockets.test {
    requires com.guicedee.examples.kotlin.websockets;
    requires org.junit.jupiter.api;

    opens com.guicedee.examples.kotlin.websockets.test to
            org.junit.platform.commons;
}
