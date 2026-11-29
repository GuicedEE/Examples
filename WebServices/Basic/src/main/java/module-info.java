module com.guicedee.examples.jaxws.basic {
    requires transitive com.guicedee.guicedinjection;
    requires transitive jakarta.xml.ws;
    requires jakarta.xml.bind;
    requires com.guicedee.webservices;
    requires org.glassfish.jaxb.runtime;

    exports com.guicedee.examples.jaxws.basic;

    opens com.guicedee.examples.jaxws.basic to
            com.google.guice,
            jakarta.xml.bind,
            org.glassfish.jaxb.runtime,
            org.apache.cxf;
}
