package com.sunsheen.hkbdp.hkdshare.servicetest.publish;


import org.osoa.sca.annotations.Remotable;

@Remotable
public interface WebServicePub {
			public String wsPublish(String jsonstr);
}
