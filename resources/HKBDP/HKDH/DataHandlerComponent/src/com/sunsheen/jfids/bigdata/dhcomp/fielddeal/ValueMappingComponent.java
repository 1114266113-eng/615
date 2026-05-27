package com.sunsheen.jfids.bigdata.dhcomp.fielddeal;

import java.util.HashMap;
import java.util.Map;

import com.sunsheen.jfids.bigdata.dhcomp.dataclean.AbstractDataComponent;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class ValueMappingComponent extends AbstractDataComponent{
	@Override
	protected FormattedData dataDeal() {
		FormattedData ret = new FormattedData();
		String keyField = (String) formMap.get("field");
		String dValue =  (String) formMap.get("default");
		Map<String,String> maps = gridToMap();
		for(Map<String, FormattedEntity> map : streamData) {
			if (map == null || !map.containsKey(keyField)) {
				ret.add(map);
				continue;
			}
			FormattedEntity entity = map.get(keyField);
			String value = entity.getValue();
			if (maps.containsKey(value))
				entity.setValue(maps.get(value));
			else
				entity.setValue(dValue);
			map.put(keyField, entity);
			ret.add(map);
		}
		return ret;
	}
	
	private Map<String,String> gridToMap() {
		Map<String,String> map = new HashMap<>();
		for (Map<String, Object> m : trimGridData(gridFields)) {
			String key = getString(m.get("source"));
			if (key == null)
				continue;
			map.put(key , getString(m.get("target")));
		}
		return map;
	}
	
	 

}
