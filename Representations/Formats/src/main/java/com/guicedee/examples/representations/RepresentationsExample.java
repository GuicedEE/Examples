package com.guicedee.examples.representations;

import com.guicedee.modules.services.excelrepresentation.IExcelRepresentation;
import com.guicedee.modules.services.jsonrepresentation.IJsonRepresentation;
import com.guicedee.modules.services.xmlrepresentation.IXmlRepresentation;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

public final class RepresentationsExample {
    public static void main(String[] args) throws Exception {
        Contact contact = new Contact();
        contact.name = "Alice";
        contact.email = "alice@example.com";

        String json = contact.toJson(true);
        String xml = contact.toXml();
        verify(contact, IJsonRepresentation.From(json, Contact.class));
        verify(contact, contact.fromXml(xml, Contact.class));

        var output = new ByteArrayOutputStream();
        try (var workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet("Contacts");
            var headers = sheet.createRow(0);
            headers.createCell(0).setCellValue("name");
            headers.createCell(1).setCellValue("email");
            var row = sheet.createRow(1);
            row.createCell(0).setCellValue(contact.name);
            row.createCell(1).setCellValue(contact.email);
            workbook.write(output);
        }
        var contacts = contact.fromExcel(new ByteArrayInputStream(output.toByteArray()), Contact.class, "Contacts");
        verify(contact, contacts.getFirst());

        System.out.println(json);
        System.out.println(xml);
        System.out.println("Spreadsheet contact: " + contacts.getFirst().email);
    }

    private static void verify(Contact expected, Contact actual) {
        if (!expected.name.equals(actual.name) || !expected.email.equals(actual.email)) {
            throw new IllegalStateException("Contact did not survive the round trip");
        }
    }

    @XmlRootElement
    @XmlAccessorType(XmlAccessType.FIELD)
    public static final class Contact
            implements IJsonRepresentation<Contact>, IXmlRepresentation<Contact>, IExcelRepresentation {
        public String name;
        public String email;
    }
}
