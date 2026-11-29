module com.guicedee.examples.representations {
    requires com.guicedee.jsonrepresentation;
    requires com.guicedee.xmlrepresentation;
    requires com.guicedee.excelrepresentation;
    requires jakarta.xml.bind;
    requires org.apache.poi.ooxml;
    requires org.apache.poi.poi;

    opens com.guicedee.examples.representations to
            com.guicedee.xmlrepresentation,
            jakarta.xml.bind,
            org.glassfish.jaxb.runtime,
            tools.jackson.databind;
}
