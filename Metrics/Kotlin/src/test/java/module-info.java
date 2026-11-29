module com.guicedee.examples.kotlin.metricssupport.test {
    requires com.guicedee.examples.kotlin.metricssupport;
    requires org.junit.jupiter.api;

    opens com.guicedee.examples.kotlin.metricssupport.test to
            org.junit.platform.commons;
}
