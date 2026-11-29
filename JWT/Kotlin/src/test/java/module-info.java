module com.guicedee.examples.kotlin.jwt.test {
    requires com.guicedee.examples.kotlin.jwt;
    requires org.junit.jupiter.api;

    opens com.guicedee.examples.kotlin.jwt.test to
            org.junit.platform.commons;
}
