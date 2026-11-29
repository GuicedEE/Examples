module com.guicedee.examples.kotlin.support.test {
    requires com.guicedee.examples.kotlin.support;
    requires org.junit.jupiter.api;

    opens com.guicedee.examples.kotlin.support.test to
            org.junit.platform.commons;
}
