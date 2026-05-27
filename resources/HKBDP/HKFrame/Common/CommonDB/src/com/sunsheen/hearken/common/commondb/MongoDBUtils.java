package com.sunsheen.hearken.common.commondb;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;


@Name("com.sunsheen.hearken.common.commondb.MongoDBUtils")
public class MongoDBUtils {
	Utilss us = new Utilss();
	@WebRemote
	public Map<String,Object> chickDatabase(Map<String,Object> map){
		
		Map<String,Object> resultMap = new HashMap<String,Object>();
		resultMap.put("code", "200");
		resultMap.put("retmsg", "连接成功！");
		try{
			us.chickConn(map.get("db_server_ip").toString(), map.get("db_server_port").toString(), map.get("db_username").toString(), map.get("db_password").toString(), map.get("database_name").toString(),map.get("connect_method").toString());
				//return resultMap;		
		}catch(Exception e){
			resultMap.put("code", "500");
			resultMap.put("retmsg", e.getMessage());
			e.printStackTrace();
		}
		return resultMap;
		
	}
	
	public List getTablesByDB(Map<String,Object> map) throws Exception{
		//return us.getAllTableByDB(us.getMongoDatabase(us.getMongoClient(map.get("db_server_ip").toString(), map.get("db_server_port").toString(), map.get("db_username").toString(), map.get("db_password").toString(), map.get("database_name").toString()), map.get("database_name").toString()));
		return us.getAllTableByDB(us.getMongoDatabase(us.getMongoDBClient(map.get("db_server_ip").toString(), map.get("db_server_port").toString(), map.get("db_username").toString(), map.get("db_password").toString(), map.get("database_name").toString(),map.get("connect_method").toString()), map.get("database_name").toString()));
		
		
	}
	
	
 	public List getDatasByFields(Map<String,Object> map, String table,List fields)  throws Exception{
		return us.getDatasByFields(us.getMongoDatabase(us.getMongoDBClient(map.get("db_server_ip").toString(), map.get("db_server_port").toString(), map.get("db_username").toString(), map.get("db_password").toString(), map.get("database_name").toString(),map.get("connect_method").toString()), map.get("database_name").toString()),table,fields);
	} 
}