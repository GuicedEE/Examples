module com.guicedee.examples.kotlin.basic.test {
    requires com.guicedee.examples.kotlin.basic;
    requires org.junit.jupiter.api;

    opens com.guicedee.examples.kotlin.basic.test to
            org.junit.platform.commons;
}
