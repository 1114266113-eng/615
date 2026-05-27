package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.log;

import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.TheNewIUDService;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.TheNewManyService;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.TheNewWebService;



public class ShareServiceCommons {
	    public void getAll() {
	        new Thread(){
	            public void run() {
	    			TheNewWebService.setAll();
	    			TheNewIUDService.setAll();
	    			TheNewManyService.setAll();
	            }
	        }.start();
	    }
}
