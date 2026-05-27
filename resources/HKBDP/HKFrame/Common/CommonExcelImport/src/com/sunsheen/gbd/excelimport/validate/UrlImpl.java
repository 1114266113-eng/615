package com.sunsheen.gbd.excelimport.validate;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UrlImpl implements IDataValid {

	@Override
	public Map<String, Object> valid(Object obj) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		//判断是否为空
		if(obj != null){
			String str=obj.toString();
			if(str!=""){
				//验证算法
				Pattern pt=Pattern.compile("^(http|www|ftp|)?(://)?(\\w+(-\\w+)*)(\\.(\\w+(-\\w+)*))*((:\\d+)?)(/(\\w+(-\\w+)*))*(\\.?(\\w)*)(\\?)?(((\\w*%)*(\\w*\\?)*(\\w*:)*(\\w*\\+)*(\\w*\\.)*(\\w*&)*(\\w*-)*(\\w*=)*(\\w*%)*(\\w*\\?)*(\\w*:)*(\\w*\\+)*(\\w*\\.)*(\\w*&)*(\\w*-)*(\\w*=)*)*(\\w*)*)$");
				Matcher mt=pt.matcher((CharSequence)str);
				
				
				if (mt.matches()) {
					retMap.put("retcode", "1");
					retMap.put("retmsg", "验证通过");
		 		} else {
		 			retMap.put("retcode", "0");
					retMap.put("retmsg", "这不是URL连接");
		 		}
			}else{
				retMap.put("retcode", "0");
				retMap.put("retmsg", "输入为空");
			}
		}else{
			retMap.put("retcode", "0");
			retMap.put("retmsg", "输入为空");
		}
		return retMap;
	}

}
