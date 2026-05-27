package com.sunsheen.di.diconfig.datasource;

import java.util.Map;

public class QuerySQLUtil {
	
	
	
	public static String getListSql(Map<String, Object> config) {
		String sql = "select * from ( " + getBaseSql(config) + " ) a ";
		//进行分页
		Object o = config.get("start");
		String limit = config.get("limit").toString();
		String limits = "";
		if (o == null || "".equals(o)) {
			limits += " limit 0,"+limit + " ";
		} else {
			String start = config.get("start").toString();
			if ("0".equals(start)) {
				
			} else {
				limits += " limit "+start+","+limit + " ";
			}
		}
		if (limits != null) {
			sql += limits;
		}
		Object b = config.get("order");
		if (b != null && !"".equals(b)) {
			sql += b.toString();
		}
		return sql;
	}
	
	public static String getCountSql(Map<String, Object> config) {
		String tableName = config.get("t").toString();
		Object condition = config.get("condition");
		String sql = getBaseSql(config);
		sql = "select count(*) from ("+sql+") a ";
		return sql;
	}
	
	private static String getBaseSql(Map<String, Object> config) {
		String tableName = config.get("t").toString();
		Object a = config.get("condition");
		String sql = "select * from " + tableName + " ";
		if (a != null && !"".equals(a)) {
			sql += a + " ";
		}
		System.out.println("基础sql:"+sql);
		return sql;
	}

}
