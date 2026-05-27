
package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call;

import javax.xml.bind.JAXBElement;
import javax.xml.bind.annotation.XmlElementDecl;
import javax.xml.bind.annotation.XmlRegistry;
import javax.xml.namespace.QName;


/**
 * This object contains factory methods for each 
 * Java content interface and Java element interface 
 * generated in the com.sunsheen.cn.meteobasicbd.webservice.call package. 
 * <p>An ObjectFactory allows you to programatically 
 * construct new instances of the Java representation 
 * for XML content. The Java representation of XML 
 * content can consist of schema derived interfaces 
 * and classes representing the binding of schema 
 * type definitions, element declarations and model 
 * groups.  Factory methods for each of these are 
 * provided in this class.
 * 
 */
@XmlRegistry
public class ObjectFactory {

    private final static QName _WsPublishResponseReturn_QNAME = new QName("", "return");
    private final static QName _WsPublishArg0_QNAME = new QName("", "arg0");

    /**
     * Create a new ObjectFactory that can be used to create new instances of schema derived classes for package: com.sunsheen.cn.meteobasicbd.webservice.call
     * 
     */
    public ObjectFactory() {
    }

    /**
     * Create an instance of {@link WsPublishResponse }
     * 
     */
    public WsPublishResponse createWsPublishResponse() {
        return new WsPublishResponse();
    }

    /**
     * Create an instance of {@link WsPublish }
     * 
     */
    public WsPublish createWsPublish() {
        return new WsPublish();
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link String }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "", name = "return", scope = WsPublishResponse.class)
    public JAXBElement<String> createWsPublishResponseReturn(String value) {
        return new JAXBElement<String>(_WsPublishResponseReturn_QNAME, String.class, WsPublishResponse.class, value);
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link Object }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "", name = "arg0", scope = WsPublish.class)
    public JAXBElement<Object> createWsPublishArg0(Object value) {
        return new JAXBElement<Object>(_WsPublishArg0_QNAME, Object.class, WsPublish.class, value);
    }

}
