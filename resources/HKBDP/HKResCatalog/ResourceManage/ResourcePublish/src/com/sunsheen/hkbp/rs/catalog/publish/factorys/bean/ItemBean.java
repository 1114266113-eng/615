package com.sunsheen.hkbp.rs.catalog.publish.factorys.bean;


import com.sunsheen.jfids.system.config.Configs;

public class ItemBean implements IItemBean {

	private String comdataitemid;//字段英文名

	private String dataitemname;//字段中文名

	private String datatype; //mysql数据库字段类型

	private String memo;  //备注

	private String length;  //数据长度
	
	private String mapdatatype;//对应数据库映射字段类型
	
	private String fulldatatype;//处理后带数据长度的数据类型



	public ItemBean() {

	}
	public ItemBean(String comdataitemid,String dataitemname,String datatype,String memo,String length) {
		this.comdataitemid = comdataitemid;
		this.dataitemname = dataitemname;
		this.datatype = datatype;
		this.memo = memo;
		this.length = length;

	}

	public String getComdataitemid() {
		return comdataitemid;
	}

	public void setComdataitemid(String comdataitemid) {
		this.comdataitemid = comdataitemid;
	}

	public String getDataitemname() {
		return dataitemname;
	}

	public void setDataitemname(String dataitemname) {
		this.dataitemname = dataitemname;
	}

	public String getDatatype() {
		return datatype;
	}

	public void setDatatype(String datatype) {
		this.datatype = datatype;
	}

	public String getMemo() {
		return memo;
	}

	public void setMemo(String memo) {
		this.memo = memo;
	}

	public String getLength() {
		return length;
	}

	public void setLength(String length) {
		this.length = length;
	}
	
	public String getMapdatatype() {
		return mapdatatype;
	}

	public void setMapdatatype(String dataBaseType) {
		String a = "";
		//处理类型中带括号的
		if(this.datatype.indexOf("(")>-1){
			a = "Map"+dataBaseType+"."+this.datatype.substring(0, this.datatype.indexOf("(")).toLowerCase();
			this.mapdatatype = Configs.get(a)+this.datatype.substring(this.datatype.indexOf("("));
		}else{
			a = "Map"+dataBaseType+"."+this.datatype.toLowerCase();
			this.mapdatatype = Configs.get(a);
		}
		//this.mapdatatype = Configs.get("Map"+dataBaseType+"."+this.datatype); //用"Map"+dataBaseType的方式组成数据查询名
		
	}
	
	public String getFulldatatype() {
		return fulldatatype;
	}

	public void setFulldatatype(String fulldatatype) {
		
		this.fulldatatype = fulldatatype;
	}

}
