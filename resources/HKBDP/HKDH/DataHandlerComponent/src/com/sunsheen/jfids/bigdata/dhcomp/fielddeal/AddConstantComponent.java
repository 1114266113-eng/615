package com.sunsheen.jfids.bigdata.dhcomp.fielddeal;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.phoenix.schema.IllegalDataException;

import com.sunsheen.jfids.bigdata.dhcomp.dataclean.AbstractDataComponent;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class AddConstantComponent extends AbstractDataComponent{
	@Override
	protected FormattedData dataDeal() {
		return add(streamData, gridFields);
	}
	
	// 添加常量
	public FormattedData add(FormattedData data,List<Map<String, Object>> gridFields) {
		FormattedData ret = new FormattedData();
		Iterator<Map<String, FormattedEntity>> it = data.iterator();
		while (it.hasNext()) {
			Map<String, FormattedEntity> map = it.next();
			for (Map<String, Object> row : gridFields) {
				String fieldName = getString(row.get("name_item"));
				if (fieldName == null)
					continue;
				if (getBoolean(row.get("empty"))) 
					map.put(fieldName, new FormattedEntity(getString(row.get("datatype")), null));
				else
					map.put(fieldName, new FormattedEntity(getString(row.get("datatype")), getString(row.get("value"))));
			}
			ret.add(map);
		}
		return ret;
	}

}