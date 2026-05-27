package com.sunsheen.hkbp.gbdcommon.tools;

import java.util.HashMap;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.config.ReadConfig;

@Name("com.sunsheen.hkbp.gbdcommon.tools.ConfigMgr")
public class ConfigMgr {

	@WebRemote
	public HashMap<String,Object> getConfigInfo(HashMap<String,Object> formData,HashMap<String,Object> paraMap){
		//调用公共的读取配置文件的方法
		String configString = ReadConfig.getConfig(paraMap.get("data").toString());
		HashMap<String,Object> retMsg = new HashMap<String,Object>();
		retMsg.put("retmsg", configString);
		retMsg.put("retcode", "0");
		
		return retMsg;
	}
}
