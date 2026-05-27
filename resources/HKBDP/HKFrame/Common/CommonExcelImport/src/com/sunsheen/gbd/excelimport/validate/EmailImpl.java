package com.sunsheen.gbd.excelimport.validate;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.*;




public class EmailImpl implements IDataValid {

	@Override
	public Map<String, Object> valid(Object obj) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		//验证算法
		if(obj != null){
			String str=obj.toString();
			if(str!=""){
				Pattern pt=Pattern.compile("\\w+([-+.]\\w+)*@\\w+([-.]\\w+)*\\.\\w+([-.]\\w+)*");
				Matcher mt=pt.matcher((CharSequence)str);
			
				if (mt.matches()) {
					retMap.put("retcode", "1");
					retMap.put("retmsg", "验证通过");
		 		} else {
		 			retMap.put("retcode", "0");
					retMap.put("retmsg", "不符合user@email.com这种格式");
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
