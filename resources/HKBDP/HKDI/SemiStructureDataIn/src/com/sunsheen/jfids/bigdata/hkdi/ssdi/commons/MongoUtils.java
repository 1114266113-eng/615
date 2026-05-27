package com.sunsheen.jfids.bigdata.hkdi.ssdi.commons;

import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

 










import com.mongodb.BasicDBObject;
import com.mongodb.Bytes;
import com.mongodb.DB;
import com.mongodb.DBCollection;
import com.mongodb.DBCursor;
import com.mongodb.DBObject;
import com.mongodb.MongoClient;
import com.mongodb.MongoClientOptions;
import com.mongodb.MongoCredential;
import com.mongodb.ServerAddress;
import com.sunsheen.jfids.backport.java.util.concurrent.ArrayBlockingQueue;

public class MongoUtils {
	
	private  ArrayBlockingQueue queue = new ArrayBlockingQueue(1000);
	private volatile boolean flag;
	
	public MongoUtils(ArrayBlockingQueue queue) {
		this.queue = queue;
		this.flag = false;
	}

	public MongoUtils() {}
	/**
	 * 不带 用户名和密码认证的
	 * 
	 * @param ip
	 * @param port
	 * @return
	 */
	public MongoClient getMongo(String ip, String port) {
		MongoClient client = null;
		try {
			client = new MongoClient(ip, Integer.parseInt(port));
		} catch (Exception e) {
			e.printStackTrace();
			System.err.println(e.getClass().getName() + ": " + e.getMessage());
		}
		return client;
	}

	/**
	 * 需要进行用户名和密码认证
	 * 
	 * @param username
	 * @param password
	 * @param ip
	 * @param port
	 * @param database
	 * @return
	 */
	public MongoClient getMongoWithSasl(String username, String password,
			String ip, String port, String database) {
		MongoCredential credential = MongoCredential.createCredential(username, database,password.toCharArray());
		MongoClient mongoClient= null;
		try {
			mongoClient = new MongoClient(new ServerAddress(ip,Integer.parseInt(port)), Arrays.asList(credential));
		} catch (NumberFormatException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
		return mongoClient;
	}

	public DB getDataBase(MongoClient client, String dataBaseName) {
		DB dataBase = client.getDB(dataBaseName);
		return dataBase;
	}

	public List<String> getAllTable(DB dataBase) {
		List<String> list = new ArrayList<>();
		for (String s : dataBase.getCollectionNames()) {
			list.add(s);
		}
		return list;
	}

	/**
	 * 该方法有待替换
	 * 
	 * @return
	 */
	public Map<String, String> getFields(DB dataBase,
			String tableName) {
		Map<String, String> retMap = new HashMap<>();
		DBObject obj= dataBase.getCollection(tableName).findOne();
		if (obj == null) {
			return retMap;
		}
		for (String s : obj.keySet()) {
			/*String type = obj.get(s).getClass().getSimpleName();
			System.out.println(type);*/
			retMap.put(s, "1");
		}
		return retMap;
	}

	public List<Map<String, Object>> getAllData(DB db,
			String tableName) {
		DBCollection collection = db.getCollection(tableName);
		DBCursor cursor = collection.find();
		// 无时间限制
		cursor.addOption(Bytes.QUERYOPTION_NOTIMEOUT);
		List<Map<String, Object>> list = new ArrayList<>();
		try {
			 try {
				 while(cursor.hasNext()) {
				  	DBObject obj = cursor.next();
				   	Map<String, Object> map = obj.toMap();
					queue.put(map);
				 }
				} catch (InterruptedException e) {
					// TODO 自动生成的 catch 块
					e.printStackTrace();
				}
		   flag = true;
		} finally {
		   cursor.close();
		}
		return list;
	}

	public static void main(String[] args) {
		try {
			// 连接到 mongodb 服务
			MongoClient mongoClient = new MongoClient("172.18.1.2", 27017);
			DB db = mongoClient.getDB("test");
			String table = "demo";
			long count = db.getCollection(table).count();
			DBCollection collection = db.getCollection(table);
			int a = 100000000;
			while(true) {
				collection.insert(new BasicDBObject("hello", "word"));
				if (a--==0)
					break;
			}
			
		/*	MongoUtils u= new MongoUtils();
			u.getAllData(db,table).forEach(it->System.out.println(it));*/
			
		
			
			
			System.out.println("count: " + count);
//			 System.out.println(mongoClient.getDatabaseNames());
			// 连接到数据库
			 
			/*for (String name : mongoDatabase.listCollectionNames()) {
				System.out.println(name);
			}*/
			//
			// for (String s : mongoDatabase.listCollectionNames()) {
			// System.out.println(s);
			// }

		} catch (Exception e) {
			e.printStackTrace();
			System.err.println(e.getClass().getName() + ": " + e.getMessage());
		}

	}
}
