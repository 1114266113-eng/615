package com.sunsheen.jfids.bigdata.dhcomp.dataclean;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.phoenix.schema.IllegalDataException;

import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class InstreadNullValueComponent extends AbstractDataComponent {
	
	

	@Override
	protected FormattedData dataDeal() {
		return insteadNull(streamData, gridFields);
	}

	// 
	public FormattedData insteadNull(FormattedData data,
			List<Map<String, Object>> gridFields) {
		FormattedData ret = new FormattedData();
		Iterator<Map<String, FormattedEntity>> it = data.iterator();
		while (it.hasNext()) {
			Map<String, FormattedEntity> map = it.next();
			for (Map<String, Object> row : gridFields) {
				String fieldName = getString(row.get("name_item"));
				if (fieldName == null)
					throw new IllegalDataException("参数数据异常：列名为 null");
				FormattedEntity entity = map.get(fieldName);
				if(entity != null && (entity.getValue() == null || entity.getValue().trim().length() == 0)) {
					String value = getString(row.get("value"));
					String date = getString(row.get("date"));
					String empty = getString(row.get("empty"));
					entity.setValue(nullValueDeal(value, date, empty, entity.getType()));
					map.put(fieldName, entity);
				}
			}
			ret.add(map);
		}
		return ret;
	}
	
	private String nullValueDeal(String replaceValue, String dateFormat, String empty, String type) {
		boolean isEmpty = getBoolean(empty);
		if (isEmpty)
			return "";
		if (type.equals("timestamp") || type.equals("time"))  
			return checkTime(replaceValue, dateFormat);
		else
			return replaceValue;
	}
	
	// 时间检测并处理
	String checkTime(String replaceValue, String dateFormat) {
		SimpleDateFormat sFormat = new SimpleDateFormat(dateFormat);
		try {
			sFormat.parse(replaceValue);
		} catch (ParseException e) {
			e.printStackTrace();
			return null;
		}
		return replaceValue;
	}
}
