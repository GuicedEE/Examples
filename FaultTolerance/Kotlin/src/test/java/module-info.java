module com.guicedee.examples.kotlin.faulttolerance.test {
    requires com.guicedee.examples.kotlin.faulttolerance;
    requires org.junit.jupiter.api;

    opens com.guicedee.examples.kotlin.faulttolerance.test to
            org.junit.platform.commons;
}
