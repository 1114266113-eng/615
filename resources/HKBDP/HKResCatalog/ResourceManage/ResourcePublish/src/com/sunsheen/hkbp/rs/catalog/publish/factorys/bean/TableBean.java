package com.sunsheen.hkbp.rs.catalog.publish.factorys.bean;

import java.util.List;


public class TableBean {

	private List<ItemBean> itemBeanList;//元数据信息集合

	private String tableCode;//表英文名

	private String tableName;//表中文名

	private String dataBaseType;//数据库类型

	//-----2018-08-21 新增表模式、存储模式
	
	private String tableSchema; 
	
	private String saveType;
	
	public String getSaveType() {
		return saveType;
	}

	public void setSaveType(String saveType) {
		this.saveType = saveType;
	}

	

	public String getTableSchema() {
		return tableSchema;
	}

	public void setTableSchema(String tableSchema) {
		this.tableSchema = tableSchema;
	}

	public List<ItemBean> getItemBeanList() {
		return itemBeanList;
	}

	public void setItemBeanList(List<ItemBean> itemBeanList) {
		this.itemBeanList = itemBeanList;
	}

	public String getTableCode() {
		return tableCode;
	}

	public void setTableCode(String tableCode) {
		this.tableCode = tableCode;
	}

	public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public String getDataBaseType() {
		return dataBaseType;
	}

	public void setDataBaseType(String dataBaseType) {
		this.dataBaseType = dataBaseType;
	}


}
