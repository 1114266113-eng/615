package com.sunsheen.gbd.excelimport.validate;

import java.util.HashMap;
import java.util.Map;

public class DataValicImpl implements IDataValid {

	@Override
	public Map<String, Object> valid(Object obj) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		//验证算法
		if(obj != null){
			String str=obj.toString();
			if(str!=""){
				if (true) {
					retMap.put("retcode", "1");
					retMap.put("retmsg", "验证通过");
		 		} else {
		 			retMap.put("retcode", "0");
					retMap.put("retmsg", "身份证号码必须18位或15位");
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
