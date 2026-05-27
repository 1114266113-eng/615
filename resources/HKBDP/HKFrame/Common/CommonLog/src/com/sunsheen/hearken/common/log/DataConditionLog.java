package com.sunsheen.hearken.common.log;

public class DataConditionLog {
	private String dbName;
	private String dataName;
	private String table;
	private String condition;
	private String idCloumnName;
	private String opType;
	private String describes;
	private String status;
	private String opperson;
	public DataConditionLog(String dbName,String dataName,String table,String condition,String idCloumnName,String opType,String describes,String status,String opperson){
		this.dbName=dbName;
		this.dataName=dataName;
		this.table=table;
		this.condition=condition;
		this.idCloumnName=idCloumnName;
		this.opType=opType;
		this.describes=describes;
		this.status=status;
		this.opperson=opperson;
	}
	

	public String getOpperson() {
		return opperson;
	}


	public void setOpperson(String opperson) {
		this.opperson = opperson;
	}


	public String getDbName() {
		return dbName;
	}


	public void setDbName(String dbName) {
		this.dbName = dbName;
	}


	public String getDataName() {
		return dataName;
	}
	public void setDataName(String dataName) {
		this.dataName = dataName;
	}
	public String getTable() {
		return table;
	}
	public void setTable(String table) {
		this.table = table;
	}
	public String getCondition() {
		return condition;
	}
	public void setCondition(String condition) {
		this.condition = condition;
	}
	public String getIdCloumnName() {
		return idCloumnName;
	}
	public void setIdCloumnName(String idCloumnName) {
		this.idCloumnName = idCloumnName;
	}
	public String getOpType() {
		return opType;
	}
	public void setOpType(String opType) {
		this.opType = opType;
	}
	public String getDescribes() {
		return describes;
	}
	public void setDescribes(String describes) {
		this.describes = describes;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	
}
