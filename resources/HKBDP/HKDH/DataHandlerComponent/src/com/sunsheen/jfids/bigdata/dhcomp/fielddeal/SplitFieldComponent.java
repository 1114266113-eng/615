package com.sunsheen.jfids.bigdata.dhcomp.fielddeal;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.dhcomp.dataclean.AbstractDataComponent;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class SplitFieldComponent extends AbstractDataComponent{
	
	@Override
	protected FormattedData dataDeal() {
		FormattedData ret = new FormattedData();
		List<Map<String, Object>>  gridData = trimGridData(gridFields);
		if (gridData.size() == 0) 
			return streamData;
		String keyField = (String) formMap.get("field");
		for(Map<String, FormattedEntity> map : streamData) {
			if (map == null || !map.containsKey(keyField)) {
				ret.add(map);
				continue;
			}
			FormattedEntity entity = map.get(keyField);
			String value = entity.getValue();
			String[] datas = value.split((String) formMap.get("separate"));
			map.remove(keyField);
			map.putAll(dataFill(datas,gridData));
			ret.add(map);
		}
		return ret;
	}
	
 
	private Map<String, FormattedEntity> dataFill(String[] datas, List<Map<String, Object>>  gridData) {
		Map<String,FormattedEntity> dataMap = new HashMap<>();
		FormattedEntity entity = null;
		int dataLength = datas.length;
		int gridLength = gridData.size();
		int length = Math.min(dataLength, gridLength);
		for (int i = 0; i < length; i++) {
			entity = new FormattedEntity(getString(gridData.get(i).get("datatype")), datas[i]);
			dataMap.put(getString(gridData.get(i).get("name_item")), entity);
		}
		return dataMap;
	}
	
}