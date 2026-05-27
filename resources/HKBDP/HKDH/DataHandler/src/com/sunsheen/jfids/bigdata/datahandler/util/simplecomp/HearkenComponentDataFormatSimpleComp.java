package com.sunsheen.jfids.bigdata.datahandler.util.simplecomp;

import java.util.HashMap;
import java.util.Map;

import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class HearkenComponentDataFormatSimpleComp {

	/**
	 * 	单值约定格式：
		"value"(map的key), "value"(FormattedEntity的key), data
	 * @param max_value
	 * @return
	 */
	public static FormattedData getFormattedDataWithSingleValue(String max_value) {
		
		FormattedData ret = new FormattedData();
		
		Map<String, FormattedEntity> map = new HashMap<String, FormattedEntity>();
		FormattedEntity fe = new FormattedEntity("value", max_value);
		map.put("value", fe);
		ret.add(map);
		
		return ret;
	}
	
	

}
