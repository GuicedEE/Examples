module com.guicedee.examples.jaxrs.basic.test {
    requires com.guicedee.examples.jaxrs.basic;
    requires org.junit.jupiter.api;
    requires java.net.http;
    requires com.guicedee.rest;
    requires com.guicedee.guicedinjection;

    opens com.guicedee.examples.jaxrs.basic.tests to
            com.google.guice,
            tools.jackson.databind,
            org.apache.cxf,
            org.junit.platform.commons;
}
