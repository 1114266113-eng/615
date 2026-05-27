package com.sunsheen.jfids.bigdata.dhcomp.fielddeal;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.phoenix.schema.IllegalDataException;

import com.sunsheen.jfids.bigdata.dhcomp.dataclean.AbstractDataComponent;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class FieldToConstantComponent extends AbstractDataComponent{
	@Override
	protected FormattedData dataDeal() {
		return constant(streamData, gridFields);
	}
	
	// 去除数据两边的空白部分
	public FormattedData constant(FormattedData data,List<Map<String, Object>> gridFields) {
		FormattedData ret = new FormattedData();
		Iterator<Map<String, FormattedEntity>> it = data.iterator();
		while (it.hasNext()) {
			Map<String, FormattedEntity> map = it.next();
			for (Map<String, Object> row : gridFields) {
				String fieldName = getString(row.get("name_item"));
				if (fieldName == null)
					throw new IllegalDataException("参数数据异常：列名为 null");
				FormattedEntity entity = map.get(fieldName);
				if (entity != null) {
					entity.setValue(getString(row.get("value")));
					map.put(fieldName, entity);
				}
			}
			ret.add(map);
		}
		return ret;
	}

}
