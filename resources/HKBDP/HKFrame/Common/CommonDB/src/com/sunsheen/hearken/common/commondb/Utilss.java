package com.sunsheen.hearken.common.commondb;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mongodb.BasicDBObject;
import com.mongodb.DB;
import com.mongodb.DBCollection;
import com.mongodb.DBCursor;
import com.mongodb.DBObject;
import com.mongodb.MongoClient;
import com.mongodb.MongoClientOptions;
import com.mongodb.MongoCredential;
import com.mongodb.ServerAddress;

public class Utilss {
	
	
	public static void main(String[] args) throws Exception {
		try {
			// 连接到 mongodb 服务
			MongoClient mongoClient = new MongoClient("172.18.130.102", 27017);

			// 连接到数据库
			DB db = mongoClient.getDB("test");

		} catch (Exception e) {
			System.err.println(e.getClass().getName() + ": " + e.getMessage());
		}
	}

	 
	/**
	 * 获取mongodb的client
	 * 
	 * @param ip
	 * @param post
	 * @param username
	 * @param password
	 * @param database
	 * @param driver
	 * @return
	 * @throws Exception
	 */
	public MongoClient getMongoDBClient(String ip, String post,
			String username, String password, String database,
			String connectmethod) throws Exception {
		if ("N".equals(connectmethod)) {// 未开启认证
			return getMongoClientByNoSasl(ip, post, database);
		} else {
			return getMongoClientBySasl(ip, post, username, password, database);
		}
	}

	/**
	 * 以认证方式获取mongodb的client
	 * 
	 * @param ip
	 *            mongodb的ip
	 * @param post
	 *            mongodb的端口
	 * @param username
	 *            mongodb的用户名
	 * @param password
	 *            mongodb的密码
	 * @param database
	 *            mongodb的数据库名
	 * @return MongoClient mongodb的client
	 * @throws Exception
	 */
	public MongoClient getMongoClientBySasl(String ip, String post,
			String username, String password, String database) throws Exception {
		MongoCredential credential = MongoCredential.createCredential(username, database,password.toCharArray());
		MongoClient mongoClient = new MongoClient(new ServerAddress(ip,Integer.parseInt(post)), Arrays.asList(credential));
		return mongoClient;
	}

	/**
	 * 以非认证的方式获取mongodb的client
	 * 
	 * @param ip
	 *            mongodb的ip
	 * @param post
	 *            mongodb的端口
	 * @param database
	 *            mongodb的数据库
	 * @return MongoClient mongodb的client
	 */
	public MongoClient getMongoClientByNoSasl(String ip, String post,
			String database) {
		// To connect to mongodb server
		MongoClient mongoClient = null;
		try{
			mongoClient = new MongoClient(ip, Integer.parseInt(post));
		}catch(Exception e){
			e.printStackTrace();
		}
		return mongoClient;
	}

	public DB getMongoDatabase(MongoClient mongoClient,
			String database) throws Exception {
		return mongoClient.getDB(database);
	}

	public void chickConn(String ip, String post, String username,
			String password, String database, String connectmethod)
			throws Exception {

		MongoClient mongoClient = null;
		DB testDatabase = null;
		try {
			mongoClient = getMongoDBClient(ip, post, username, password,
					database, connectmethod);
			testDatabase = getMongoDatabase(mongoClient, database);
			if (mongoClient == null || testDatabase == null) {
				throw new Exception("连接mongodb失败！client为空或database为空！");
			}
			// 通过操作数据判断是否连接成功
			testDatabase.getCollectionNames();
			/*for (Object object : listConnName) {
				// System.out.println(object.toString());
			}*/
			// 遍历

		} catch (Exception e) {
			if (e.getMessage().contains("saslStart")) {// 说明服务端并没有开启认证
				throw new Exception(
						"连接mongodb出现异常！异常信息：该mongodb并未开启认证，请确认配置是否正确！");
			} else {
				throw new Exception("连接mongodb出现异常！异常信息：" + e.getMessage());
			}
		} finally {
			mongoClient.close();
		}
	}

	/**
	 * 不带认证的方式连接mongodb
	 * 
	 * @param ip
	 * @param post
	 * @param database
	 * @throws Exception
	 */
	public void simpleConnect(String ip, String post, String database)
			throws Exception {

		// To connect to mongodb server
		MongoClient mongoClient = null;
		try {
			mongoClient = new MongoClient(ip, Integer.parseInt(post));

			// Now connect to your databases
			DB databases = mongoClient.getDB(database);

			for (String name : databases.getCollectionNames()) {
				// System.out.println(name);
			}
		} catch (Exception e) {
			throw new Exception("连接mongodb出现异常！异常信息：" + e.getMessage());
		} finally {
			mongoClient.close();
		}
	}
/*
	public boolean insert(DB db, String table, Document document) {
		DBCollection collection = db.getCollection(table);
		collection.inser
		long count = collection.count(document);

		System.out.println("count: " + count);
		if (count == 1) {
			System.out.println("文档插入成功");
			return true;
		} else {
			System.out.println("文档插入失败");
			return false;
		}

	}*/

/*	public void createCol(DB db, String table) {
		db.create
		System.out.println("集合创建成功");
	}*/

	public List<Map<String, Object>> queryAll(DB db, String table) {
		DBCollection collection = db.getCollection(table);
		DBCursor cursor = collection.find();
		List<Map<String, Object>> list = new ArrayList<>();
		try {
		   while(cursor.hasNext()) {
			   DBObject obj = cursor.next();
			   Map<String, Object> map = obj.toMap();
			   list.add(map);
		   }
		} finally {
		   cursor.close();
		}
		System.out.println("检索全部完毕");
		return list;
	}

	public List getAllTableByDB(DB db) {
		List tableList = new ArrayList();
		for (String name : db.getCollectionNames()) {
			Map tableMap = new HashMap();
			tableMap.put("code", name);
			tableMap.put("text", name);
			tableList.add(tableMap);
		}
		return tableList;

	}

	/*
	 * public List getAllFieldsByTable(MongoDatabase db,String tableName){
	 * FindIterable<Document> findIterable = db.getCollection(tableName).find();
	 * MongoCursor<Document> mongoCursor = findIterable.iterator();
	 * while(mongoCursor.hasNext()){ System.out.println(mongoCursor.next()); }
	 * 
	 * 
	 * MongoCollection<Document> collection = db.getCollection(tableName);
	 * FindIterable<Document> iterable = collection.find();
	 * 
	 * List<Map<String,Integer>> list = new ArrayList<Map<String,Integer>>();
	 * MongoCursor<Document> cursor = iterable.iterator(); while
	 * (cursor.hasNext()) { Document user = cursor.next(); user }
	 * System.out.println("检索全部完毕"); return list; }
	 */

	 public List getDatasByFields(DB db, String table, List fields) {
		DBCollection collection = db.getCollection(table);
		BasicDBObject basicDBObject = new BasicDBObject();
		for (int j = 0; j < fields.size(); j++) {
			basicDBObject.put(fields.get(j).toString(), true);
		}
		DBCursor cursor = collection.find();
		List<Map> list = new ArrayList<>();
		while (cursor.hasNext()) {
			DBObject user = cursor.next();
			Map jsonString = user.toMap();
			list.add(jsonString);
		}
		return list;
	} 
	
}
