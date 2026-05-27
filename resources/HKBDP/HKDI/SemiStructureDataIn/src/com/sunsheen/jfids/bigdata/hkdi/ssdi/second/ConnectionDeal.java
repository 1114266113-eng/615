package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.bigdata.hkdi.ssdi.commons.CommonConnectionPool;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class ConnectionDeal {
	
	public static Map<String,Object> info(String configId){
		Map<String,Object> retMap = new HashMap<>();
		DBSession session = DataBaseUtil.getHibernateSession();
		String sql = " select a.*,c.db_server_ip,c.database_type,c.database_name,c.db_server_port,c.db_username, " +
				 "c.db_password,c.database_driver from " +
 				 " (select tabletype,rescatacode,dataclassid from  com_rescatalog where comrescatalogid='"+configId+"') a "+
 				 " left JOIN com_class_connection  b on a.dataclassid = b.class_id	 "+
 				 " left join db_config_connect c on b.connection_id = c.connect_id";
		System.out.println("sql : " +sql);
		Map<String,Object> dataMap = (Map<String, Object>) session.createSQLQuery(sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		String schema = dataMap.get("tabletype").toString();
		String tablename = dataMap.get("dataclassid").toString();
		String ip = dataMap.get("db_server_ip").toString();
		String database_type = dataMap.get("database_type").toString();
		String database_name = dataMap.get("database_name").toString();
		String port = dataMap.get("db_server_port").toString();
		String username = dataMap.get("db_username").toString();
		String password = dataMap.get("db_password").toString();
		String driver = dataMap.get("database_driver").toString();
		Connection conn = getConnect(ip, database_type, database_name, port, username, password, driver);
		retMap.put("connection", conn);
		retMap.put("schema", schema);
		retMap.put("tablename", tablename);
		retMap.put("url", ip+":"+port+"/"+database_name);
		dataMap.putAll(retMap);
		return dataMap;
		
	}
	
	public static Connection getConnect(String ip,String database_type,String database_name,String port,String username,String password,String driver){
		switch (database_type.toUpperCase()) {
		case "POSTGRESQL":
			String pgurl = "jdbc:postgresql://"+ip+":"+port+"/"+database_name+"";
			return CommonConnectionPool.getConnect(driver, pgurl, username, password, database_type);
		case "ORACLE":
			String orclUrl = "	jdbc:oracle:thin:@//"+ip+":"+port+"/"+database_name+"";
			CommonConnectionPool.getConnect(driver, orclUrl, username, password, database_type);
		default:
			return null;
		}
	}

}
