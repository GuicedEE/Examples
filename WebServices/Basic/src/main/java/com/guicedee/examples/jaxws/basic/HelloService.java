package com.guicedee.examples.jaxws.basic;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.ws.RequestWrapper;
import jakarta.xml.ws.ResponseWrapper;

/**
 * Simple SOAP web service interface using JAX-WS annotations.
 */
@WebService(targetNamespace = HelloService.NAMESPACE, name = "HelloService")
public interface HelloService {
    String NAMESPACE = "http://examples.guicedee.com/hello";

    @WebMethod(operationName = "sayHello")
    @WebResult(name = "greeting")
    @RequestWrapper(
            localName = "sayHello",
            targetNamespace = NAMESPACE,
            className = "com.guicedee.examples.jaxws.basic.HelloService$SayHelloRequest")
    @ResponseWrapper(
            localName = "sayHelloResponse",
            targetNamespace = NAMESPACE,
            className = "com.guicedee.examples.jaxws.basic.HelloService$SayHelloResponse")
    String sayHello(@WebParam(name = "name") String name);

    // Declare the document wrappers so CXF can load them during native startup.
    @XmlRootElement(name = "sayHello", namespace = NAMESPACE)
    @XmlType(name = "sayHello", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    class SayHelloRequest {
        @XmlElement(name = "name")
        public String name;
    }

    @XmlRootElement(name = "sayHelloResponse", namespace = NAMESPACE)
    @XmlType(name = "sayHelloResponse", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    class SayHelloResponse {
        @XmlElement(name = "greeting")
        public String greeting;
    }
}
