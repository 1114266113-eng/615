package com.sunsheen.jfids.common;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.Table;

import org.hibernate.annotations.GenericGenerator;

@Entity
@Table(name="datalog")
public class DataLog implements java.io.Serializable{
	@Id
	@GeneratedValue(generator = "uuid")
    @GenericGenerator(name = "uuid", strategy = "uuid")
	private String id;//id 主键
	private String dbname;//数据所在数据仓库  JRK、GXK
	private String dataname;//数据名称
	private String tablename;//数据所在表名
	private String rowid;//数据id
	private String optype;//数据操作   处理、分析、接入、脱敏脱密
	private String describes;//操作描述
	private String status;//操作状态  成功、失败
	private String opperson;
	public DataLog(String dbName,String dataName,String table,String rowid,String opType,String describes,String status,String opperson){
		this.dbname=dbName;
		this.dataname=dataName;
		this.tablename=table;
		this.rowid=rowid;
		this.optype=opType;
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



	public String getId() {
		return id;
	}

	



	public String getDbname() {
		return dbname;
	}


	public void setDbname(String dbname) {
		this.dbname = dbname;
	}


	public void setId(String id) {
		this.id = id;
	}


	public String getDataname() {
		return dataname;
	}
	public void setDataname(String dataname) {
		this.dataname = dataname;
	}
	public String getTablename() {
		return tablename;
	}
	public void setTablename(String tablename) {
		this.tablename = tablename;
	}
	public String getRowid() {
		return rowid;
	}
	public void setRowid(String rowid) {
		this.rowid = rowid;
	}
	public String getOptype() {
		return optype;
	}
	public void setOptype(String optype) {
		this.optype = optype;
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
