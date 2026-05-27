package com.sunsheen.jfids.bigdata.dhcomp.fielddeal;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.phoenix.schema.IllegalDataException;

import com.sunsheen.jfids.bigdata.dhcomp.dataclean.AbstractDataComponent;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class RenameFieldComponent extends AbstractDataComponent{
	@Override
	protected FormattedData dataDeal() {
		return rename(streamData, gridFields);
	}
	
	// 列重命名
	public FormattedData rename(FormattedData data,List<Map<String, Object>> gridFields) {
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
					map.remove(fieldName);
					map.put(getString(row.get("name")), entity);
				}
			}
			ret.add(map);
		}
		return ret;
	}

}
