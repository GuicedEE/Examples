package com.guicedee.examples.representations;

import com.guicedee.modules.services.excelrepresentation.IExcelRepresentation;
import com.guicedee.modules.services.jsonrepresentation.IJsonRepresentation;
import com.guicedee.modules.services.xmlrepresentation.IXmlRepresentation;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import tools.jackson.core.JacksonException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public final class RepresentationsExample {
    private static final String CONTACT_NAMESPACE = "urn:guiced:examples:contacts";

    public static void main(String[] args) throws Exception {
        Contact contact = new Contact();
        contact.name = "Alice";
        contact.email = "alice@example.com";

        String json = contact.toJson(true);
        String xml = contact.toXml();
        verify(contact, IJsonRepresentation.From(json, Contact.class));
        verifyMalformedJsonIsRejected();
        if (!xml.contains(CONTACT_NAMESPACE)) {
            throw new IllegalStateException("XML did not contain the contact namespace");
        }
        verify(contact, contact.fromXml(xml, Contact.class));

        var output = new ByteArrayOutputStream();
        try (var workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet("Contacts");
            var headers = sheet.createRow(0);
            headers.createCell(0).setCellValue("name");
            headers.createCell(1).setCellValue("email");
            var row = sheet.createRow(1);
            row.createCell(0).setCellValue(contact.name);
            var email = row.createCell(1);
            email.setCellValue(contact.email);
            var text = workbook.createCellStyle();
            text.setDataFormat(workbook.createDataFormat().getFormat("@"));
            email.setCellStyle(text);
            workbook.write(output);
        }
        byte[] spreadsheet = output.toByteArray();
        try (var reopened = new XSSFWorkbook(new ByteArrayInputStream(spreadsheet))) {
            var email = reopened.getSheet("Contacts").getRow(1).getCell(1);
            if (!"@".equals(email.getCellStyle().getDataFormatString())) {
                throw new IllegalStateException("The email cell did not retain its text format");
            }
        }
        var contacts = contact.fromExcel(new ByteArrayInputStream(spreadsheet), Contact.class, "Contacts");
        verify(contact, contacts.getFirst());

        System.out.println(json);
        System.out.println(xml);
        System.out.println("Spreadsheet contact: " + contacts.getFirst().email);
        System.out.println("REPRESENTATIONS_OK");
    }

    private static void verifyMalformedJsonIsRejected() throws IOException {
        try {
            IJsonRepresentation.From("invalid JSON", Contact.class);
        } catch (JacksonException expected) {
            return;
        }
        throw new IllegalStateException("Malformed JSON should be rejected");
    }

    private static void verify(Contact expected, Contact actual) {
        if (!expected.name.equals(actual.name) || !expected.email.equals(actual.email)) {
            throw new IllegalStateException("Contact did not survive the round trip");
        }
    }

    @XmlRootElement(namespace = CONTACT_NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static final class Contact
            implements IJsonRepresentation<Contact>, IXmlRepresentation<Contact>, IExcelRepresentation {
        public String name;
        public String email;
    }
}
