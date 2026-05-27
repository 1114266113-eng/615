package com.sunsheen.gbd.excelimport.validate;

import java.util.Map;
import java.util.HashMap;



public class CompareImpl implements IDataValid {

	@Override
	public Map<String, Object> valid(Object obj) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		//验证算法
		if(obj != null){
			String str=obj.toString();
			if(str!=""){
				char chr[]=new char[1000];
				chr=(char[]) obj;
		
				
				
				if (chr.length<=18) {
					retMap.put("retcode", "1");
					retMap.put("retmsg", "验证通过");
		 		} else {
		 			retMap.put("retcode", "0");
					retMap.put("retmsg", "输入值超出范围");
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
