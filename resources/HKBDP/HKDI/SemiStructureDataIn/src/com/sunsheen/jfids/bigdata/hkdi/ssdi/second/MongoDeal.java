package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

import java.sql.Connection;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;

import org.hibernate.transform.Transformers;

import com.mongodb.MongoClient;
import com.sunsheen.jfids.backport.java.util.concurrent.ArrayBlockingQueue;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.commons.DBUtils;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.commons.MongoUtils;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.mongo.MongoDI;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class MongoDeal {
	
	public static Map<String,Object> execute(String configid,String dataclassid){
		String sql1 = "	select * from mongo_map_temp where configid='"+configid+"'";
		String sql2 = "select a.*,t.* "+
				      " from "+
					  "  (select * from in_ss_config where configid='"+configid+"') a  "+
					  " left  JOIN  "+
					  " (select connect_id,connect_method,connect_name,db_server_ip,db_server_port,db_username,db_password,database_name from db_config_connect) t "+
					  " on a.connectionid = t.connect_id";
		DBSession session = DataBaseUtil.getHibernateSession();
		// 物理表的列和源数据表的映射
		List<Map<String,String>> dataList = session.createSQLQuery(sql1).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		// 获取 MonggoDB 的配置参数 
		Map<String,String> cfgMap =  (Map<String, String>) session.createSQLQuery(sql2).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		
		
//		Map<String,String> mapping = convertToMap(dataList);
		 
		Map<String,Object> dbMap = ConnectionDeal.info(dataclassid);
		
	    Map<String,Object> vmMap = createMap(configid,cfgMap,dataList,dbMap);
		
	    boolean flag = MongoDI.execute(vmMap,configid);
	    
	    
	    Map<String,Object> retMap =  new HashMap<>();
	    retMap.put("flag", flag);
		return retMap;
	}
	
	  private static  Map<String,Object> createMap(String configId, Map<String,String> mongo, List<Map<String,String>> mapList, Map<String,Object> db){
	        HashMap<String,Object> cMap = new HashMap<>();
	        SimpleDateFormat sFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
	        cMap.put("in_db_config_id",configId);
	        cMap.put("tar_connect_name","目标库连接名");
	        cMap.put("tar_db_server_ip",db.get("db_server_ip"));
	        cMap.put("tar_database_type",db.get("database_type"));
	        cMap.put("tar_database_name",db.get("database_name"));
	        cMap.put("tar_db_username",db.get("db_username"));
	        cMap.put("tar_db_password",db.get("db_password"));
	        cMap.put("tar_db_server_port",db.get("db_server_port"));
	        cMap.put("batch",UUID.randomUUID().toString().replaceAll("-", ""));
	        cMap.put("source_db_server_ip",mongo.get("db_server_ip"));
	        cMap.put("source_db_server_port",mongo.get("db_server_port"));
	        cMap.put("source_database_name",mongo.get("database_name"));
	        cMap.put("source_table_name",mongo.get("dataclassname"));
	        cMap.put("target_table_name",db.get("dataclassid"));
	        
	        cMap.put("dataclassid",mongo.get("dataclassid"));
	        cMap.put("dataclassname",mongo.get("dataclassname"));
	       
	        cMap.put("startTime",sFormat.format(new Date()));
	        String value = (String) mongo.get("incremental_value");
	        System.out.println("incremental_value: " + value);
	        cMap.put("sourceFieldMaxValue",value);
	        System.out.println("incremental_field:" + mongo.get("incremental_field"));
	        cMap.put("incremental_field",mongo.get("incremental_field"));
	        if (value == null || value.trim().length() == 0)
	        	cMap.put("query","");
			else {
				try {
					cMap.put("query","{date:{'$gt':{'$date':'"+sFormat.format(hourDeal(sFormat.parse(value),-8)).replace(" ","T")+"Z"+"'}}}");
				} catch (ParseException e) {
					e.printStackTrace();
				}
			}


	        //字段映射
	        List<HashMap<String,Object>> list = new ArrayList<HashMap<String,Object>>();
	       
	        for (Map<String,String> map : mapList){
	            HashMap<String,Object> fieldMap = new HashMap<String,Object>();
	            fieldMap.put("source_field_type",typeConvert(map.get("target_type")));
	            fieldMap.put("source_field",map.get("source_field"));
	            fieldMap.put("target_field",map.get("target_field"));
	            list.add(fieldMap);
	        }
	        HashMap<String,Object> fieldMap = new HashMap<String,Object>();
            fieldMap.put("source_field_type","String");
            fieldMap.put("source_field","_id");
            fieldMap.put("target_field","SYSSOURCEID");
            list.add(fieldMap);
	        cMap.put("fieldMapList",list);
	        return cMap;
	    }
	  
	  public static Date hourDeal(Date date,int hour) {
		  Calendar calendar = Calendar.getInstance();
		  calendar.setTime(date);
		  calendar.add(Calendar.HOUR_OF_DAY, hour);
		  return calendar.getTime();
	  }
	  
	  public static String typeConvert(String type) {
		  if (type.equals("date")) {
			  return "Date";
		  } else if (type.indexOf("timestamp")!=-1) {
			  return "Timestamp";
		  } else if (type.indexOf("number")!=-1) {
			  return "Number";
		  } else {
			  return "String";
		  }
	  }
	
	
	/*public static Map<String,Object> execute(String configid,String dataclassid){
		String sql1 = "	select * from mongo_map_temp where configid='"+configid+"'";
		String sql2 = "select a.connectionid,a.configid,a.intable,a.dataclassname,t.* "+
				      " from "+
					  "  (select * from in_ss_config where configid='"+configid+"') a  "+
					  " left  JOIN  "+
					  " (select connect_id,connect_method,connect_name,db_server_ip,db_server_port,db_username,db_password,database_name from db_config_connect) t "+
					  " on a.connectionid = t.connect_id";
		DBSession session = DataBaseUtil.getHibernateSession();
		// 物理表的列和源数据表的映射
		List<Map<String,String>> dataList = session.createSQLQuery(sql1).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		// 获取 MonggoDB 的配置参数 
		Map<String,String> cfgMap =  (Map<String, String>) session.createSQLQuery(sql2).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		Map<String,String> mapping = convertToMap(dataList);
		ArrayBlockingQueue queue = new ArrayBlockingQueue(10000);
		Map<String,Object> retMap =  new HashMap<>();
		CountDownLatch latch = new CountDownLatch(2);
		// 开启一个线程获取 monggoDB 数据
		new Thread(new Runnable() {
			@Override
			public void run() {
				 getMongoDBData(cfgMap,queue);
				 latch.countDown();
				 System.out.println("获取数据结束！！！");
			}
		}).start();
		
		// 获取 MongoDB 数据
		new Thread(new Runnable() {
			@Override
			public void run() {
				long count= 0;
				while (latch.getCount()==2 || queue.size() >0 ) {
					synchronized (this) {
						if (queue.size() >0) {
							List<Map<String,Object>> mongoData  = new ArrayList<>();
							queue.drainTo(mongoData);
							System.out.println("获取数据：" +mongoData.size());
							// 将 MongoDB 数据转换位适合存储的数据
							List<Map<String,Object>> storeList = finalData(mongoData,mapping);
							// 将 MongoDB 数据入库
							Map<String,Object> dbMap = ConnectionDeal.info(dataclassid);
							Connection conn = (Connection) dbMap.get("connection");
							String schema = dbMap.get("schema") + "";
							String tablename = dbMap.get("tablename") + "";
							try {
								DBUtils.commonInsertByKeys(storeList, conn, tablename, schema);
								count += storeList.size();
								System.out.println("当前写入成功： " +storeList.size() + "  总共写入： " +count);
							} catch (SQLException e) {
								System.out.println("写入失败!!!");
								retMap.put("flag",false);
								e.printStackTrace();
							}
						}
					}
				}
				latch.countDown();
			}
		}).start();
		 
		try {
			latch.await();
		} catch (InterruptedException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
		System.out.println("monggo 执行结束 ！！！");
		retMap.putIfAbsent("flag", true);
		return  retMap;
	}*/
	
	
	private static List<Map<String,Object>> finalData(List<Map<String,Object>> dataList,Map<String,String> dataMap){
		List<Map<String,Object>> retList = new ArrayList<>();
		Map<String,Object> retMap =null;
		for(Map<String,Object> map : dataList){
			retMap = new HashMap<>();
			for(Map.Entry<String, String> entry : dataMap.entrySet()) {
				String target_field = entry.getKey();
				String source_field = entry.getValue();
				map = upperKey(map);
				if(map.containsKey(source_field)){
					retMap.put(target_field, map.get(source_field));
				}
			}
			retList.add(retMap);
		}
		return retList;
	}
	private static Map<String,Object> upperKey(Map<String, Object> map){
		Map<String,Object> retMap = new HashMap<>();
		for(Map.Entry<String, Object> entry : map.entrySet()) {
			retMap.put(entry.getKey().toUpperCase(), entry.getValue());
		}
		return retMap;
	}
	/**
	 * 源数据字段和目标数据字段的映射
	 * @param list
	 * @return
	 */
	public static Map<String,String> convertToMap(List<Map<String,String>> list){
		Map<String,String> retMap = new HashMap<>();
		for(Map<String,String> map : list){
			retMap.put(map.get("target_field").toUpperCase(),map.get("source_field").toUpperCase());
		}
		return retMap;
	}
	
	/**
	 * 获取源数据
	 * @param dataMap
	 * @return
	 */
	public static void getMongoDBData(Map<String,String> dataMap,ArrayBlockingQueue queue){
		 String connect_method = dataMap.get("connect_method")+"";
		 String username = dataMap.get("db_username")+"";
		 String password = dataMap.get("db_password")+"";
		 String ip = dataMap.get("db_server_ip")+"";
		 String port =  dataMap.get("db_server_port")+"";
		 String database = dataMap.get("database_name")+"";
		 String tableName = dataMap.get("dataclassname")+"";
		 MongoUtils mongo = new MongoUtils(queue);
		 MongoClient client;
		 if(connect_method.equals("Y")){
			 client = mongo.getMongoWithSasl(username, password, ip, port, database);
		 }else{
			 client = mongo.getMongo(ip, port);
		 }
		 mongo.getAllData(client.getDB(database), tableName);
	}

	
}
