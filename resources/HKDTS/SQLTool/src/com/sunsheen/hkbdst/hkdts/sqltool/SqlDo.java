package com.sunsheen.hkbdst.hkdts.sqltool;

import java.sql.Connection;
import java.util.Map;

public interface SqlDo {
	public Map<String,Object> doSql(Map<String,Object> map) throws Exception;
	
	public Connection getConnection(Map<String,Object> map) throws Exception;
}
