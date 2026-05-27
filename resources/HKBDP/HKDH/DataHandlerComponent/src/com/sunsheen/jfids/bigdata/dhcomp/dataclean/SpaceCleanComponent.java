package com.sunsheen.jfids.bigdata.dhcomp.dataclean;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class SpaceCleanComponent extends AbstractDataComponent {

	@Override
	protected FormattedData dataDeal() {
		List<String> fields = getField(gridFields);
		FormattedData data = trim(streamData, fields);
		return data;
	}
	
	// 获取参数列表
	public List<String> getField(List<Map<String, Object>> params) {
		List<String> retList = new ArrayList<>();
		for (Map<String, Object> map : params) {
			retList.add(map.get("name_item").toString());
		}
		return retList;
	}
	
	// 去除数据两边的空白部分
	public FormattedData trim(FormattedData data,List<String> fields) {
		FormattedData ret = new FormattedData();
		Iterator<Map<String, FormattedEntity>> it = data.iterator();
		while (it.hasNext()) {
			Map<String, FormattedEntity> map = it.next();
			for (String s : fields) {
				FormattedEntity entity = map.get(s);
				if (entity != null && entity.getValue() != null) {
					if (entity.getType().equals("varchar") || entity.getType().equals("char") || entity.getType().equals("text")) {
						entity.setValue(entity.getValue().trim());
					}
					map.put(s, entity);
				}
			}
			ret.add(map);
		}
		return ret;
	}

	

}
