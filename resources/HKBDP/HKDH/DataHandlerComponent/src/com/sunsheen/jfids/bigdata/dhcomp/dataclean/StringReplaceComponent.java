package com.sunsheen.jfids.bigdata.dhcomp.dataclean;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import clojure.main;

import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class StringReplaceComponent extends AbstractDataComponent {
	
	@Override
	protected FormattedData dataDeal() {
		List<Row> fields = getField(gridFields);
		FormattedData data = replace(streamData, fields);
		return data;
	}

	// 封装获取参数
	private List<Row> getField(List<Map<String, Object>> params) {
		List<Row> retList = new ArrayList<>();
		Row row = null;
		for (Map<String, Object> map : params) {
			row = new Row().nameItem(map.get("name_item"))
					.dataType(map.get("datatype"))
					.regrex(map.get("regrex"))
					.search(map.get("search"))
					.replace(map.get("replace"))
					.isNull(map.get("isnull"))
					.caseSensitive(map.get("caseSensitive"))
					.fieldReplace(map.get("filedReplace"));
			retList.add(row);
		}
		return retList;
	}

	// 字符串替换
	private FormattedData replace(FormattedData data, List<Row> fields) {
		FormattedData ret = new FormattedData();
		Iterator<Map<String, FormattedEntity>> it = data.iterator();
		while (it.hasNext()) {
			Map<String, FormattedEntity> map = it.next();
			for (Row row : fields) {
				FormattedEntity entity = map.get(row.nameItem);
				if (entity != null && entity.getValue() != null) {
					if (row.dataType.equals("varchar") || row.dataType.equals("char") ||  row.dataType.equals("text")) {
						entity.setValue(dataReplace(row, entity.getValue(), row.dataType));
					}
					map.put(row.nameItem, entity);
				}
			}
			ret.add(map);
		}
		return ret;
	}
	
	// 字符串替换实现
	private  String dataReplace(Row row, String value, String type) {
		if (row.isNull)
			return null;
		if (row.fieldReplace)
			return row.replace;
		if (row.caseSensitive)
			return value.replaceAll("(?i)"+translate(row.search), row.replace);
		else
			return value.replaceAll(translate(row.search), row.replace);
	}
	
	private String translate(String data) {
		switch (data) {
		case ".":
		case "*":
		case "+":
		case "\\":
		case "^":
		case "(":
		case ")":
		case "[":
		case "]":
		case "{":
		case "}":
		case "$":
		case "?":
		case "|":
			data = "\\"+data;
		default:
			break;
		}
		return data;
	}
	private class Row {
		  String nameItem;
		  String dataType;
		  boolean regrex;
		  String search;
		  String replace;
		  boolean isNull;
		  boolean caseSensitive;
		  boolean fieldReplace;
		  Row(){}
		  Row nameItem(Object nameItem) {
			  this.nameItem = fillString(nameItem);
			  return this;
		  }
		  
		  Row dataType(Object dataType) {
			  this.dataType = fillString( dataType);
			  return this;
		  }
		  
		  Row search(Object search) {
			  this.search = fillString(search);
			  return this;
		  }
		  
		  Row replace(Object replace) {
			  this.replace = fillString(replace);
			  return this;
		  }
		  
		  Row regrex(Object regrex) {
			  this.regrex = fillBoolean(regrex);
			  return this;
		  }
		  
		  Row isNull(Object isNull) {
			  this.isNull = fillBoolean(isNull);
			  return this;
		  }
		  
		  Row caseSensitive(Object caseSensitive) {
			  this.caseSensitive = fillBoolean(caseSensitive);
			  return this;
		  }
		  
		  Row fieldReplace(Object fieldReplace) {
			  this.fieldReplace = fillBoolean(fieldReplace);
			  return this;
		  }
		  
		  private boolean fillBoolean(Object value) {
			  if (value == null || value.equals("0") || value.equals("否"))
				  return  false;
			  else if (value.equals("1") || value.equals("是"))
				  return true;
			  else
				  throw new IllegalStateException("无法解析的数据： " + value);
		  }
		  
		  private String fillString(Object value) {
			  if (value == null)
				  throw new IllegalStateException("选择字段为空!!!");
			  if (value instanceof String)
				  return (String)value;
			  else
				  throw new IllegalStateException("数据无法转换为字符串!!!");
			 
		  }
		  
		
	}
	
	public static void main(String[] args) {
		 String data = "123.456";
		 System.out.println(data.replaceAll("\\.", "*"));
	}

}
