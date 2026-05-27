package com.sunsheen.hkbdst.hkdts.sqltool;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.bigdata.greenplum.GPUtil;
import com.sunsheen.jfids.bigdata.hbase.client.HBaseUtil;
import com.sunsheen.jfids.bigdata.hive.HiveUtil;
import com.sunsheen.jfids.bigdata.hive.common.config.HiveJDBCConfig;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
@Name("com.sunsheen.hkbdst.hkdts.sqltool.SqlTool")
public class SqlTool {
	@WebRemote
	public Map<String,Object> doSqlString(Map<String,Object> map) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String,Object> resultMap = new HashMap<String,Object>();
		//首先判断数据库类型
		try{
			if("ODS".equals(map.get("dbType"))||"DW".equals(map.get("dbType"))||"DM".equals(map.get("dbType"))){
				SqlDo sqlDo = new GreenplumSqlDo();
				resultMap = sqlDo.doSql(map);
			}else if("hive".equals(map.get("dbType"))){
				SqlDo sqlDo = new HiveSqlDo();
				resultMap = sqlDo.doSql(map);
			}else if("hbase".equals(map.get("dbType"))){
				SqlDo sqlDo = new HBaseSqlDo();
				resultMap = sqlDo.doSql(map);
			}
			
		}catch(Exception e){
			//e.printStackTrace();
			throw new Exception(e.getMessage());
		}finally{
			session.close();
		}
		return resultMap;
	}
	@WebRemote
	public List<Map<String,Object>> getDBTree(String dbType){
		List<Map<String,Object>> resultList = new ArrayList();
		//if("greenplum".equals(dbType)||"greenplum"==dbType){
		//if(dbType.contains("greenplum")){
		
		
		if(dbType.equals("ODS")||dbType.equals("DW")||dbType.equals("DM")){
			String dbSchema = "public";
			Connection gpCon = null;
			try{
				/*
				if("greenplum(DI)".equals(dbType)||"greenplum(DI)"==dbType){
					gpCon = GPUtil.getConn().getContent();
				}else if("greenplum(DW)".equals(dbType)||"greenplum(DW)"==dbType){
					gpCon = GPDBUtil.getConnect(Configs.get("DataHandlerConfig.driver"), 
							Configs.get("DataHandlerConfig.url"), Configs.get("DataHandlerConfig.db_username"), Configs.get("DataHandlerConfig.db_password"));
				}
				*/
				//----18-10-11修改判断条件
				gpCon = GPUtil.getConn().getContent();
				if("ODS".equals(dbType)||"ODS"==dbType){
					dbSchema = "public";
				}else if("DW".equals(dbType)||"DW"==dbType){
					dbSchema = "dw";
				}else if("DM".equals(dbType)||"DM"==dbType){
					dbSchema = "dm";
				}
				DatabaseMetaData meta = gpCon.getMetaData();
				String[] types = {"TABLE"}; 
				ResultSet rs = null;
				rs=meta.getTables(null, dbSchema, "%", types);
				Map<String, Object> paramr = new HashMap<String, Object>();
				paramr.put("id", "greemplumId");
				paramr.put("code", "greemplum");
				paramr.put("name", "greemplum");
				//paramr.put("text", "greemplum");
				paramr.put("grade", "1");
				paramr.put("belongto", "");
				paramr.put("belongtotext", "");
				paramr.put("sequence", "1");
				//paramr.put("leaf", "false");
				
				int i =0;
				Map<String, Object> param = null;
				List<Map<String,Object>> gpCList = new ArrayList();
				
				while(rs.next()){
					
					param = new HashMap<String, Object>();
					
					param.put("id", "gp_"+rs.getString(3));
					param.put("code", rs.getString(3));
					param.put("name", rs.getString(3));
					param.put("text", rs.getString(3));
					param.put("grade", "2");
					param.put("belongto", "greemplumId");
					param.put("belongtotext", "greemplum");
					param.put("sequence", ++i);
					param.put("leaf", "true");
					gpCList.add(param);
				}
				paramr.put("text", "greemplum("+gpCList.size()+"个对象)");
				if(gpCList.size() == 0){
					paramr.put("leaf", "false");
				}else{
					paramr.put("children", gpCList);
				}
				resultList.add(paramr);
			}catch(Exception e){
				e.printStackTrace();
			}finally{
				GPUtil.closeConnection(gpCon);
			}
		}else if("hive".equals(dbType)||"hive"==dbType){

			HiveJDBCConfig hiveConfig = null;
			Connection hiveCon = null;
			try{
				//hiveConfig = new HiveJDBCConfig("org.apache.hive.jdbc.HiveDriver", "jdbc:hive2://store02.hdp:10000/mydatabase?useUnicode=true&characterEncoding=UTF-8", "hive", "hive");
				hiveConfig = new HiveJDBCConfig(Configs.get("SqlToolConfig.hiveDriver"), Configs.get("SqlToolConfig.url"), Configs.get("SqlToolConfig.username"), Configs.get("SqlToolConfig.password"));
				hiveCon = HiveUtil.getConn(hiveConfig).getContent();
				DatabaseMetaData meta = hiveCon.getMetaData();
				String[] types = {"TABLE"}; 
				ResultSet rs = null;
				rs=meta.getTables(null, null, "%", types);
				
				//组装数据
				Map<String, Object> paramr = new HashMap<String, Object>();
				paramr.put("id", "hiveId");
				paramr.put("code", "hive");
				paramr.put("name", "hive");
				//paramr.put("text", "hive");
				paramr.put("grade", "1");
				paramr.put("belongto", "");
				paramr.put("belongtotext", "");
				paramr.put("sequence", "1");
				//paramr.put("leaf", "false");
				
				int i =0;
				Map<String, Object> param = null;
				List<Map<String,Object>> gpCList = new ArrayList();
				
				
				
				while(rs.next()){
					param = new HashMap<String, Object>();
					
					param.put("id", "hive_"+rs.getString(3));
					param.put("code", rs.getString(3));
					param.put("name", rs.getString(3));
					param.put("text", rs.getString(3));
					param.put("grade", "2");
					param.put("belongto", "hiveId");
					param.put("belongtotext", "hive");
					param.put("sequence", ++i);
					param.put("leaf", "true");
					gpCList.add(param);
					
				}
				paramr.put("text", "hive("+gpCList.size()+"个对象)");
				if(gpCList.size() == 0){
					paramr.put("leaf", "false");
				}else{
					paramr.put("children", gpCList);
				}
				resultList.add(paramr);
			}catch(Exception e){
				e.printStackTrace();
			}finally{
				HiveUtil.closeConnection(hiveCon);
			}
			
		}else if("hbase".equals(dbType)||"hbase"==dbType){
			try {
				//HBaseUtil hbaseUtil = new HBaseUtil();
				//List tableList = hbaseUtil.getTableNames("default");
				System.setProperty("zookeeper.sasl.client", "false");
				HBaseUtil hbaseUtil = new HBaseUtil();
				List tableList = hbaseUtil.getTableNames();
				Map<String, Object> paramr = new HashMap<String, Object>();
				paramr.put("id", "hbaseId");
				paramr.put("code", "hbase");
				paramr.put("name", "hbase");
				//paramr.put("text", "hbase");
				paramr.put("grade", "1");
				paramr.put("belongto", "");
				paramr.put("belongtotext", "");
				paramr.put("sequence", "1");
				
				int i =0;
				Map<String, Object> param = null;
				List<Map<String,Object>> gpCList = new ArrayList();
				
				for(int j = 0;j<tableList.size();j++){
					String tableName = tableList.get(j).toString();
					if(tableName.startsWith("SYSTEM.")){
						continue;
					}
					param = new HashMap<String, Object>();
					
					param.put("id", "hbase_"+tableName);
					param.put("code", tableName);
					param.put("name", tableName);
					param.put("text", tableName);
					param.put("grade", "2");
					param.put("belongto", "hbaseId");
					param.put("belongtotext", "hbase");
					param.put("sequence", ++i);
					param.put("leaf", "true");
					gpCList.add(param);
				}
				paramr.put("text", "hbase("+gpCList.size()+"个对象)");
				if(gpCList.size() == 0){
					paramr.put("leaf", "false");
				}else{
					paramr.put("children", gpCList);
				}
				resultList.add(paramr);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}
		
		return resultList;
	}
	
	//public 
}
