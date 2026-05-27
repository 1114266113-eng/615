package com.sunsheen.jfids.bigdata.dhcomp.dataclean;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.phoenix.schema.IllegalDataException;

 

import com.sunsheen.jfids.bigdata.dhcomp.dataclean.common.MD5Utils;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class MD5EncryptionComponent extends AbstractDataComponent{

	@Override
	protected FormattedData dataDeal() {
		return encrypt(streamData, gridFields);
	}
	
	// MD5 加密
	private FormattedData encrypt(FormattedData data,List<Map<String, Object>> gridFields) {
		FormattedData ret = new FormattedData();
		Iterator<Map<String, FormattedEntity>> it = data.iterator();
		while (it.hasNext()) {
			Map<String, FormattedEntity> map = it.next();
			for (Map<String, Object> row : gridFields) {
				String fieldName = getString(row.get("name_item"));
				if (fieldName == null)
					throw new IllegalDataException("参数数据异常：列名为 null");
				FormattedEntity entity = map.get(fieldName);
				if (entity != null && entity.getValue() != null) {
					if (entity.getType().equals("varchar") || entity.getType().equals("char") || entity.getType().equals("text")) {
						entity.setValue(MD5Utils.getMD5(entity.getValue()));
					}
					map.put(fieldName, entity);
				}
			}
			ret.add(map);
		}
		return ret;
	}

}
