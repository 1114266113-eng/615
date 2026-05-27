package com.sunsheen.jfids.bigdata.dhcomp.dataclean;

import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.datahandler.util.SqlExcuteForData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class DataRemoveInValidComponent extends AbstractDataComponent {

	@Override
	protected FormattedData dataDeal() {
		System.out.println("do DataRemoveInValidComponent");
		return datadistinct(this.formMap, gridFields);
	}

	private FormattedData datadistinct(Map<String, Object> formMap,
			List<Map<String, Object>> gridFields) {
		
		
		String tablename = (String)formMap.get("tablename");
		String fieldname = (String)formMap.get("fieldname");
		String outtablename = (String)formMap.get("outtablename");
		
		
//		String sql = "INSERT INTO " + outtablename + " (" + fieldname + ") " +
//				"SELECT DISTINCT " + fieldname + " " +
//				"FROM " + tablename + "";
		
		String sql = "INSERT INTO " + outtablename + " (" + fieldname + ") " +
				"SELECT " + fieldname + " " +
				"FROM " + tablename + "" +
				"WHERE " + fieldname + " IS NOT NULL AND TRIM(" + fieldname + ") <> ''";
		
		SqlExcuteForData.insertNewBatch(sql);
		
//		FormattedEntity formattedEntity = data.get(0).get("name");
//		String type = formattedEntity.getType();
//		String value = formattedEntity.getValue();
//		System.out.println("type : " + type);
//		System.out.println("value : " + value);
		
		FormattedData ret = new FormattedData();
//		Iterator<Map<String, FormattedEntity>> it = data.iterator();
//		while (it.hasNext()) {
//			Map<String, FormattedEntity> map = it.next();
//			for (Map<String, Object> row : gridFields) {
//				String fieldName = getString(row.get("name_item"));
//				if (fieldName == null)
//					throw new IllegalDataException("参数数据异常：列名为 null");
//				FormattedEntity entity = map.get(fieldName);
//				if (entity != null && entity.getValue() != null) {
//					if (entity.getType().equals("varchar") || entity.getType().equals("char") || entity.getType().equals("text")) {
//						entity.setValue(MD5Utils.getMD5(entity.getValue()));
//					}
//					map.put(fieldName, entity);
//				}
//			}
//			ret.add(map);
//		}
		return ret;
	}

}
