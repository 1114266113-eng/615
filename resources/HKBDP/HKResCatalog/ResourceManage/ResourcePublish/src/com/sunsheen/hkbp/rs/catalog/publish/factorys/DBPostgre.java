package com.sunsheen.hkbp.rs.catalog.publish.factorys;

import java.util.Iterator;

import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.ItemBean;

public class DBPostgre extends ADataBaseDDL {

	protected void setFullDataType() {
		// 设置ItemBean的元数据类型fulldatatype的值
		for (Iterator<ItemBean> iterator = tableBean.getItemBeanList()
				.iterator(); iterator.hasNext();) {
			ItemBean itemBean = iterator.next();
			String datatype = itemBean.getDatatype();// 数据类型
			//Integer length = itemBean.getLength().intValue();// 数据字段长度
			String length = itemBean.getLength();
			itemBean.setMapdatatype(tableBean.getDataBaseType());// 设置元数据映射类型
			String mapdatatype = itemBean.getMapdatatype();// 获得元数据映射类型
			String fulldatatype = "";
			if(mapdatatype.contains("(")){
				fulldatatype = mapdatatype;
			}else if(mapdatatype.equals("date")&&length.equals("0")){//date类型处理
				fulldatatype = mapdatatype;
			}
			else if (length != null && !length.equals("0") && length!="" && !length.equals("") && datatype != null
					&& !datatype.contains("int")
					&& !mapdatatype.contains("byte")
					&& !"text".equalsIgnoreCase(mapdatatype)
					&& !datatype.contains("time") && !datatype.contains("date")) {
				fulldatatype = mapdatatype + "(" + length + ")";
			} else if (length.equals("0") && "varchar".equalsIgnoreCase(datatype)) {
				fulldatatype = mapdatatype + "(255)";
			} else {
				fulldatatype = mapdatatype;
			}
			itemBean.setFulldatatype(fulldatatype);
		}
	}

	protected String getQueryCoumnSql() {
		return "select column_name from information_schema.columns where table_name=?";
	}

	protected String getUpdate_error_templet() {
		return "VMSql.postUpdateError";
	}

	protected String getUpdate_templet() {
		return "VMSql.postUpdate";
	}

	protected String getCreat_templet() {
		return "VMSql.postCreate";
	}

	protected String getCreat_error_templet() {
		return "VMSql.postCreateError";
	}

	protected String getTableName(String tableSpace) {
		if(null==tableSpace||tableSpace.equals("")){
			return "SELECT tablename FROM pg_tables where tablename=? and schemaname='public'";
		}else{
			return "SELECT tablename FROM pg_tables where tablename=? and schemaname='"+tableSpace+"'";
		}
		
	}

}
