package com.guicedee.examples.jaxws.secured;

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
 * Secured SOAP web service interface. WS-Security (WSS4J) can be configured
 * via CXF interceptors for authentication and message-level encryption.
 */
@WebService(targetNamespace = SecureService.NAMESPACE, name = "SecureService")
public interface SecureService {
    String NAMESPACE = "http://examples.guicedee.com/secure";

    @WebMethod(operationName = "getSecureData")
    @WebResult(name = "data")
    @RequestWrapper(
            localName = "getSecureData",
            targetNamespace = NAMESPACE,
            className = "com.guicedee.examples.jaxws.secured.SecureService$GetSecureDataRequest")
    @ResponseWrapper(
            localName = "getSecureDataResponse",
            targetNamespace = NAMESPACE,
            className = "com.guicedee.examples.jaxws.secured.SecureService$GetSecureDataResponse")
    String getSecureData(@WebParam(name = "token") String token);

    @XmlRootElement(name = "getSecureData", namespace = NAMESPACE)
    @XmlType(name = "getSecureData", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    class GetSecureDataRequest {
        @XmlElement(name = "token")
        public String token;
    }

    @XmlRootElement(name = "getSecureDataResponse", namespace = NAMESPACE)
    @XmlType(name = "getSecureDataResponse", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    class GetSecureDataResponse {
        @XmlElement(name = "data")
        public String data;
    }
}
