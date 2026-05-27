package com.sunsheen.hkbp.rs.catalog.publish.factorys;

import java.util.Iterator;

import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.ItemBean;

public class DBOracle extends ADataBaseDDL {

	protected void setFullDataType() {
		// 设置ItemBean的元数据类型fulldatatype的值
		for (Iterator<ItemBean> iterator = tableBean.getItemBeanList()
				.iterator(); iterator.hasNext();) {
			ItemBean itemBean = iterator.next();
			String datatype = itemBean.getDatatype();// 数据类型
			//Integer length = itemBean.getLength().intValue();
			String length = itemBean.getLength();
			;// 数据字段长度
			itemBean.setMapdatatype(tableBean.getDataBaseType());// 设置元数据映射类型
			String mapdatatype = itemBean.getMapdatatype();// 获得元数据映射类型
			String fulldatatype = "";
			if (length != null && length != "0" && datatype != null
					&& !datatype.contains("int")
					&& !mapdatatype.contains("NUMBER")
					&& !mapdatatype.contains("DECIMAL")
					&& !mapdatatype.contains("CLOB")
					&& !"BLOB".equalsIgnoreCase(mapdatatype)
					&& !datatype.contains("time") && !datatype.contains("date")) {
				fulldatatype = mapdatatype + "(" + length + " BYTE)";
			} else if (length == "0" && "varchar".equalsIgnoreCase(datatype)) {
				fulldatatype = mapdatatype + "(255 BYTE)";
			} else if (length != null
					&& length != "0"
					&& datatype != null
					&& ("DECIMAL".equals(mapdatatype) || "NUMBER"
							.equals(mapdatatype))) {
				fulldatatype = mapdatatype + "(" + length + ")";
			} else {
				fulldatatype = mapdatatype;
			}
			itemBean.setFulldatatype(fulldatatype);
			itemBean.setComdataitemid(itemBean.getComdataitemid().toUpperCase());// 设置元数据字段名大写
		}
	}

	protected String getQueryCoumnSql() {
		return "SELECT t.COLUMN_NAME FROM USER_TAB_COLUMNS t where t.TABLE_NAME=?";
	}

	protected String getUpdate_error_templet() {
		return "VMSql.orclUpdateError";
	}

	protected String getUpdate_templet() {
		return "VMSql.orclUpdate";
	}

	protected String getCreat_templet() {
		return "VMSql.orclCreate";
	}

	protected String getCreat_error_templet() {
		return "VMSql.orclCreateError";
	}

	protected String getTableName(String tableSpace) {
		tableBean.setTableCode(tableBean.getTableCode().toUpperCase());// 表名转大写
		return "SELECT table_name FROM user_tables where table_name=?";
	}

}
