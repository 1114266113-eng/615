package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call.WebServiceDo;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.IdsDataBaseUtil;

@Name("testWebService")
@Scope(ScopeType.SESSION)
public class WebService {
	private DBSession ss=IdsDataBaseUtil.getHibernateSession();
	@WebRemote
	public Map testWebService(){
		new WebServiceDo().wsDo();
		//System.out.println("------------------------执行了=="+content);
		
		
		return new HashMap();
	}
}
