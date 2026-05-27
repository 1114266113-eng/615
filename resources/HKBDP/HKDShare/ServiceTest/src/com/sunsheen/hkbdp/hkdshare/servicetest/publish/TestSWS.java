package com.sunsheen.hkbdp.hkdshare.servicetest.publish;

import com.sunsheen.jfids.axiom.om.OMAbstractFactory;
import com.sunsheen.jfids.axiom.om.OMElement;
import com.sunsheen.jfids.axiom.om.OMFactory;
import com.sunsheen.jfids.axiom.om.OMNamespace;
import com.sunsheen.jfids.axis2.AxisFault;
import com.sunsheen.jfids.axis2.addressing.EndpointReference;
import com.sunsheen.jfids.axis2.client.Options;
import com.sunsheen.jfids.axis2.client.ServiceClient;

public class TestSWS {
	public TestSWS(){
		method3();
	}
    /** 
     * 第一种 
     * MyEclipse 生成客户端方式 
     */  
	 public  String method3() {  
		  
	        OMElement result = null;  
	        try {  
	            // String url = "http://localhost:8080/axis2ServerDemo/services/StockQuoteService";    
	            String url = "http://localhost:8888/axis2/services/WebServicePub?wsdl";  
	  
	            Options options = new Options();  
	            // 指定调用WebService的URL    
	            EndpointReference targetEPR = new EndpointReference(url);  
	            options.setTo(targetEPR);  
	            // options.setAction("urn:getPrice");    
	  
	            ServiceClient sender = new ServiceClient();  
	            sender.setOptions(options);  
	  
	            OMFactory fac = OMAbstractFactory.getOMFactory();  
	            String tns = "http://publish.webservice.meteobasicbd.cn.sunsheen.com";  
	            // 命名空间，有时命名空间不增加没事，不过最好加上，因为有时有事，你懂的    
	            OMNamespace omNs = fac.createOMNamespace(tns, "");  
	  
	            OMElement method = fac.createOMElement("wsPublish", omNs);  
	            OMElement symbol = fac.createOMElement("serviceId", omNs);  
	            // symbol.setText("1");    
	            symbol.setText("1");;  
	            method.addChild(symbol);  
	            method.build();  
	  
	            result = sender.sendReceive(method);  
	  
	            System.out.println("*************** " + result);  
	            //<ns:getNameResponse xmlns:ns="http://jh.com"><ns:return>欢迎您。 Axis2 Echo String </ns:return></ns:getNameResponse>  
	  
	        } catch (AxisFault axisFault) {  
	            axisFault.printStackTrace();  
	        }  
	        return result + "";  
	    }  
}
