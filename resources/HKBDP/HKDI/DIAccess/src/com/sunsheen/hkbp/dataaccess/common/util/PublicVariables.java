package com.sunsheen.hkbp.dataaccess.common.util;

import java.text.SimpleDateFormat;
import java.util.Date;

public class PublicVariables {
	public static final String DATABASE_TYPE_ORACLE = "ORACLE";
	public static final String DATABASE_TYPE_MYSQL = "MYSQL";
	public static final String DATABASE_TYPE_SQLSERVER = "SQLSERVER";
	public static final String DATABASE_TYPE_POSTGRESQL = "POSTGRESQL";
	public static final String CONNECT_METHOD_SERVICENAME = "SERVICE_NAME";
	public static final String CONNECT_METHOD_SID = "SSID";
	
	public static final String WHETHER_YES = "Y";
	public static final String WHETHER_NO = "N";
	
	public static final String ORACLE_DATATYPE_DATE = "DATE";
	public static final String ORACLE_DATATYPE_NUMBER = "NUMBER";
	public static final String ORACLE_DATATYPE_TIMESTAMP = "TIMESTAMP";
	
	public static final String MYSQL_DATATYPE_INTEGER = "integer";
	public static final String MYSQL_DATATYPE_NUMBER = "NUMBER";
	public static final String MYSQL_DATATYPE_INT = "int";
	public static final String MYSQL_DATATYPE_DATE = "DATE";
	public static final String MYSQL_DATATYPE_TIMESTAMP = "TIMESTAMP";
	
	public static final String SQLSERVER_DATATYPE_DATETIME = "DATETIME";
	public static final String SQLSERVER_DATATYPE_DATE = "DATE";
	
	public static final String POSTGRESQL_DATATYPE_DATE = "DATE";
	public static final String POSTGRESQL_DATATYPE_TIMESTAMP = "TIMESTAMP";
	public static final String POSTGRESQL_DATATYPE_INT4 = "INT4";
	
	/**
	 * 把object对象转换成String
	 * 
	 * @param o
	 * @return
	 */
	public static String ObjectToString(Object o) {
		return o == null ? "" : o.toString().trim();
	}
	
	public static String getSystemTime(String dateFormat){
		SimpleDateFormat df = new SimpleDateFormat(dateFormat);//设置日期格式
		return df.format(new Date());// new Date()为获取当前系统时间
	}
}
