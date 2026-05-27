package com.sunsheen.jfids.bigdata.datahandler.util;




import java.io.BufferedReader;
import java.io.IOException;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;
import org.postgresql.jdbc.PgArray;
import org.postgresql.util.PGTime;
import org.postgresql.util.PGTimestamp;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class SqlExcuteForData {

	public static void saveRowByMap(Map<String, Object> dataMap, String tableName, Connection conn) {
		String sqlStr = getSaveRowByMapSqlStr(dataMap, tableName);
		insertNewBatch(sqlStr, conn);
	}

	public static Connection getConnection(String dataBase) {
		Connection conn = null;
		try {
			conn = DataBaseUtil.getHibernateSession(dataBase).getSession()
					.getSessionFactory().getConnectionProvider()
					.getConnection();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return conn;
	}

	public static Connection getConnection() {
		Connection conn = null;
		try {
			conn = DataBaseUtil.getHibernateSession().getSession()
					.getSessionFactory().getConnectionProvider()
					.getConnection();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return conn;
	}

	/** JDBC 方式 执行SQL查询语句，返回一个List<HashMap<String,Object>> 对象,一个HashMap元素对应一条数据库记录
	 * @param sql
	 * @param conn
	 * @return
	 */
	public static List<Map<String, Object>> execute_SQLQuery(String sql, Connection conn) {
		List<Map<String,Object>> rsList = new ArrayList<Map<String,Object>>();
		Statement sm;
		ResultSet rs = null;
		try {
			sm = conn.createStatement();
			rs = sm.executeQuery(sql);
			ResultSetMetaData rsmd = rs.getMetaData();//rs为查询结果集
			String name = null;
			Object value = null;
			int count=rsmd.getColumnCount();
			//获取所有字段名称Map
			while (rs.next()) {
				HashMap<String, Object> hm = new HashMap<String, Object>();
				for (int i = 1; i <= count; i++) {
					name = rsmd.getColumnName(i);
					value = rs.getObject(name);
					hm.put(name, value);
				}
				rsList.add(hm);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return rsList;
	}


	public static boolean transactionExcute(List<String> sqlList) {
		DBSession session = DataBaseUtil.getHibernateSession();
		session.beginTransaction();
		try {
			for (String sql : sqlList) {
				session.createSQLQuery(sql).executeUpdate();
			}
			session.commit();
			return true;
		} catch (Exception e) {
			e.printStackTrace();
			session.rollback();
		}
		return false;
	}


	/**
	 *
	 * @param sqlListMap  组成SQL语句的Map 的 List集合
	 * @param tableName
	 * @param database
	 * @return
	 */
	public static int batchUpdateForPostgre(List<Map<String, Object>> sqlListMap, String tableName, String database) {

		List<String> sqlList = CreateObjectUtil.getList();
		for (Map<String, Object> dataMap : sqlListMap) {
			List<String> cList = CreateObjectUtil.getList();
			String tag = "";
			String values = "";
			for (String key : dataMap.keySet()) {
				cList.add(key);
				if (key.equalsIgnoreCase("condition") || key.equalsIgnoreCase("index")) {//数据库关键字，需要特殊处理
					tag += "`" + key + "`" + ",";
				} else {
					tag += "\"" + key + "\",";
				}

				Object c = dataMap.get(key);
				if (c instanceof String) {
					if ("griddata".equals(key)) {//专门为postgre存储格点数据的格式准备的
						values += c + ",";
					} else {
						values += "'" + c + "',";
					}

				} else {
					values += c + ",";
				}
			}
			tag = tag.substring(0, tag.length() - 1);
			values = values.substring(0, values.length() - 1);
			String sql4Insert = "insert into " + tableName + " (" + tag + ") "
					+ "values (" + values + ")";
			sqlList.add(sql4Insert);
		}
		Connection conn = getConnection("postgresDBFormal");
		batchUpdate(sqlList, conn);//方法内有关闭conn

		return 0;
	}

	public static int batchUpdateNoCloseConn(List<String> sqlList, Connection conn) {
		try {
			conn.setAutoCommit(false);
			Statement sm = conn.createStatement();
//			for (String sql : sqlList) {
			for (int i = 0; i < sqlList.size(); i ++) {
				sm.addBatch(sqlList.get(i));
				if(i % 500 == 0){
					//执行batch
					sm.executeBatch();
					//清空batch
					sm.clearBatch();
				}
			}
			//执行batch
			sm.executeBatch();
			//清空batch
			sm.clearBatch();
			//提交数据
			conn.commit();
			return 0;
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
//			if (conn != null) {
//            	try {
//					conn.close();
//				} catch (SQLException e) {
//					e.printStackTrace();
//				}
//            }
		}
		return -1;
	}

	public static int batchUpdate(List<String> sqlList, Connection conn) {
		try {
			conn.setAutoCommit(false);
			Statement sm = conn.createStatement();
//			for (String sql : sqlList) {
			for (int i = 0; i < sqlList.size(); i ++) {
				sm.addBatch(sqlList.get(i));
				if(i % 500 == 0){
					//执行batch
					sm.executeBatch();
					//清空batch
					sm.clearBatch();
				}
			}
			//执行batch
			sm.executeBatch();
			//清空batch
			sm.clearBatch();
			//提交数据
			conn.commit();
			return 0;
		} catch (SQLException e) {
			/**
			 * 74转移数据到44时，需要屏蔽这里的打印
			 */
//			e.printStackTrace();
		} finally {
			/**
			 * 74转移数据到44时，需要屏蔽这里的关闭操作
			 */
//			if (conn != null) {
//            	try {
//					conn.close();
//				} catch (SQLException e) {
//					e.printStackTrace();
//				}
//            }
		}
		return -1;
	}

	public static int batchUpdate(List<String> sqlList) {
		Connection  conn = getConnection();
		try {
			conn.setAutoCommit(false);
			Statement sm = conn.createStatement();
//			for (String sql : sqlList) {
			for (int i = 0; i < sqlList.size(); i ++) {
				sm.addBatch(sqlList.get(i));
				if(i % 500 == 0){
					//执行batch
					sm.executeBatch();
					//清空batch
					sm.clearBatch();
				}
			}
			//执行batch
			sm.executeBatch();
			//清空batch
			sm.clearBatch();
			//提交数据
			conn.commit();
			return 0;
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			if (conn != null) {
				try {
					conn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		return -1;
	}

	public static int insertNewBatch(String sql4TableName) {
		System.out.println("sql : " + sql4TableName);
		DBSession session = DataBaseUtil.getHibernateSession();
		int num = session.createSQLQuery(sql4TableName).executeUpdate();
		return num;
	}

	public static int insertNewBatch(String sql, Connection conn) {
		Statement sm = null;
		try {
			sm = conn.createStatement();
			int i = sm.executeUpdate(sql);
			return i;
		} catch (SQLException e) {
			System.out.println("error sql : " + sql);
			e.printStackTrace();
		} finally {
			if (sm != null) {
				try {
					sm.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		return 0;
	}

	public static int insertNewBatch(String sql4TableName, String database) {
		DBSession session = DataBaseUtil.getHibernateSession(database);
		int num = session.createSQLQuery(sql4TableName).executeUpdate();
		return num;
	}

	public static List<Map<String,Object>> getDatasBySqlMap(String sqlmapName, Map<String, Object> params) {
		DBSession session = DataBaseUtil.getHibernateSession();
		Query query = session.createDySQLQuery(sqlmapName, params);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		@SuppressWarnings("unchecked")
		List<Map<String,Object>> mapList = (List<Map<String,Object>>)query.list();
		return mapList;
	}

	public static List<Map<String,Object>> getDatasBySql(String sqlStr) {
		DBSession session = DataBaseUtil.getHibernateSession();
		Query query = session.createSQLQuery(sqlStr);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		@SuppressWarnings("unchecked")
		List<Map<String,Object>> mapList = (List<Map<String,Object>>)query.list();
		return mapList;
	}

	public static List<HashMap<String,Object>> getDatasBySql(String sqlStr, String database) {
		DBSession session = DataBaseUtil.getHibernateSession(database);
		Query query = session.createSQLQuery(sqlStr);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		@SuppressWarnings("unchecked")
		List<HashMap<String,Object>> mapList = (List<HashMap<String,Object>>)query.list();
		return mapList;
	}

	public static List<Map<String,Object>> getDatasBySql2(String sqlStr, String database) {
		DBSession session = DataBaseUtil.getHibernateSession(database);
		Query query = session.createSQLQuery(sqlStr);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		@SuppressWarnings("unchecked")
		List<Map<String,Object>> mapList = (List<Map<String,Object>>)query.list();
		return mapList;
	}

	public static List<Map<String,Object>> getDatasBySql(String sqlStr, String database, String de) {
		DBSession session = DataBaseUtil.getHibernateSession(database);
		Query query = session.createSQLQuery(sqlStr);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		@SuppressWarnings("unchecked")
		List<Map<String,Object>> mapList = (List<Map<String,Object>>)query.list();
		return mapList;
	}


	public static void saveRowByMap(Map<String, Object> dataMap, String tableName) {
		String sqlStr = getSaveRowByMapSqlStr(dataMap, tableName);
		insertNewBatch(sqlStr);
	}

	public static String getSaveRowByMapSqlStr(Map<String, Object> dataMap, String tableName) {
		List<String> cList = CreateObjectUtil.getList();
		String tag = "";
		String values = "";
		for (String key : dataMap.keySet()) {
			cList.add(key);
			if (key.equalsIgnoreCase("condition") || key.equalsIgnoreCase("index")) {//数据库关键字，需要特殊处理
				tag += "`" + key + "`" + ",";
			} else {
				tag += key + ",";
			}

			Object c = dataMap.get(key);
			if (c instanceof String) {
				values += "'" + c + "',";
			} else {
				values += c + ",";
			}
		}
		tag = tag.substring(0, tag.length() - 1);
		values = values.substring(0, values.length() - 1);
		String sql4Insert = "insert into " + tableName + " (" + tag + ") "
				+ "values (" + values + ")";
		return sql4Insert;
	}

	public static void saveRowByMap(Map<String, Object> dataMap, String tableName, String database) {
		String sqlStr = getSaveRowByMapSqlStr(dataMap, tableName);
		insertNewBatch(sqlStr, database);
	}


	/**
	 * 保存实体
	 * @param obj
	 */
	public static void saveEntity(Object obj) {
		DBSession session = DataBaseUtil.getHibernateSession();
		try {
			session.beginTransaction();
			session.save(obj);
			session.commit();
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
		}
	}

	/**
	 *
	 * @param metaInfoMap
	 * 	locateKey : 定位修改行的字段名
	 * 	locateValue : 定位修改行的字段值
	 * 	updateKey : 目标修改字段名
	 * 	updateValue : 目标修改字段值
	 * @param tableName
	 */

	public static void updateRowByMapForXugu(Map<String, Object> dataMap, String tableName) {

		String locateKey = (String)dataMap.get("locateKey");
		String locateValue = (String)dataMap.get(locateKey);
		dataMap.remove("locateKey");
		List<String> cList = CreateObjectUtil.getList();
		String tag = "";
		for (String key : dataMap.keySet()) {
			cList.add(key);
			if (key.equalsIgnoreCase("condition") || key.equalsIgnoreCase("index")) {//数据库关键字，需要特殊处理
				tag += "`" + key + "`" + "";
			} else {
				tag += key + "";
			}
			tag += " = ";
			Object c = dataMap.get(key);
			if (c instanceof String) {
//				tag += "'" + c + "', ";
				if ("sysdate".equals(c)) {//虚谷数据库和oracle一样，系统时间不用单引号
					tag += c + ", ";
				} else {
					tag += "'" + c + "', ";
				}
			} else {
				tag += "'" + c + "', ";
			}

		}
		tag = tag.substring(0, tag.length() - 2);
		String sql4Insert = "update " + tableName + " set " + tag + " "
				+ "where " + locateKey + " = '" + locateValue + "'";
		insertNewBatch(sql4Insert);
	}

	/**
	 *
	 * @param metaInfoMap
	 * 	locateKey : 定位修改行的字段名
	 * 	locateValue : 定位修改行的字段值
	 * 	updateKey : 目标修改字段名
	 * 	updateValue : 目标修改字段值
	 * @param tableName
	 */

	public static void updateRowByMap(Map<String, Object> dataMap, String tableName) {

		String locateKey = (String)dataMap.get("locateKey");
		String locateValue = (String)dataMap.get(locateKey);
		dataMap.remove("locateKey");
		List<String> cList = CreateObjectUtil.getList();
		String tag = "";
		for (String key : dataMap.keySet()) {
			cList.add(key);
			if (key.equalsIgnoreCase("condition") || key.equalsIgnoreCase("index")) {//数据库关键字，需要特殊处理
				tag += "`" + key + "`" + "";
			} else {
				tag += key + "";
			}
			tag += " = ";
			Object c = dataMap.get(key);
			if (c instanceof String) {
				tag += "'" + c + "', ";
			} else {
				tag += "'" + c + "', ";
			}

		}
		tag = tag.substring(0, tag.length() - 2);
		String sql4Insert = "update " + tableName + " set " + tag + " "
				+ "where " + locateKey + " = '" + locateValue + "'";
		insertNewBatch(sql4Insert);
	}


	/**
	 * postgre 数据库专用方法
	 * @param dataMap
	 * @param tableName
	 * @param database
	 */
	public static void saveRowByMapForPostgre(Map<String, Object> dataMap,
											  String tableName, String database) {
		List<String> cList = CreateObjectUtil.getList();
		String tag = "";
		String values = "";
		for (String key : dataMap.keySet()) {
			cList.add(key);
			if (key.equalsIgnoreCase("condition") || key.equalsIgnoreCase("index")) {//数据库关键字，需要特殊处理
				tag += "`" + key + "`" + ",";
			} else {
				tag += "\"" + key + "\",";
			}

			Object c = dataMap.get(key);
			if (c instanceof String) {
				if ("griddata".equals(key)) {//专门为postgre存储格点数据的格式准备的
					values += "ARRAY" + String.valueOf(c).replace("{", "[").replace("}", "]") + ",";
				} else {
					values += "'" + c + "',";
				}
			} else if (c instanceof PgArray) {
				values += "ARRAY" + String.valueOf(c).replace("{", "[").replace("}", "]") + ",";
			}  else if (c instanceof Timestamp || c instanceof Date) {
				values += "'" + c + "',";
			} else {
				values += c + ",";
			}
		}
		tag = tag.substring(0, tag.length() - 1);
		values = values.substring(0, values.length() - 1);
		String sql4Insert = "insert into " + tableName + " (" + tag + ") "
				+ "values (" + values + ")";
//		PrintLogSimpleComp.printLogBySystemOut(sql4Insert);

		insertNewBatch(sql4Insert, database);
	}

	public static void saveRowByMapForXugu(Map<String, Object> dataMap,
										   String tableName) {
		String sqlStr = getSaveRowByMapSqlStrForXugu(dataMap, tableName);
		insertNewBatch(sqlStr);
	}

	/**
	 * 为了适配 HashMap 参数
	 * @param dataMap
	 * @param tableName
	 */
	public static void saveRowByMapForXugu(HashMap<String, Object> dataMap,
										   String tableName) {
		Map<String, Object> map = CreateObjectUtil.getMap();
		for (String key : dataMap.keySet()) {
			map.put(key, dataMap.get(key));
		}
		String sqlStr = getSaveRowByMapSqlStrForXugu(map, tableName);
		insertNewBatch(sqlStr);
	}

	public static String getSaveRowByMapSqlStrForXugu(
			Map<String, Object> dataMap, String tableName) {
		List<String> cList = CreateObjectUtil.getList();
		String tag = "";
		String values = "";
		for (String key : dataMap.keySet()) {
			cList.add(key);
			if (key.equalsIgnoreCase("condition") || key.equalsIgnoreCase("index")) {//数据库关键字，需要特殊处理
				tag += "`" + key + "`" + ",";
			} else {
				tag += key + ",";
			}

			Object c = dataMap.get(key);
			if (c instanceof String) {
				if ("sysdate".equals(((String) c).toLowerCase())) {//虚谷数据库和oracle一样，系统时间不用单引号
					values += c + ",";
				} else {
					values += "'" + c + "',";
				}
			} else {
				values += c + ",";
			}
		}
		tag = tag.substring(0, tag.length() - 1);
		values = values.substring(0, values.length() - 1);
		String sql4Insert = "insert into " + tableName + " (" + tag + ") "
				+ "values (" + values + ")";
		return sql4Insert;
	}

	/** 将字CLOB转成STRING类型
	 * @param clob
	 * @return
	 * @throws SQLException
	 * @throws IOException
	 */
	public static String clobToString(Clob clob) throws SQLException, IOException {

		String reString = "";
		java.io.Reader is = clob.getCharacterStream();// 得到流
		BufferedReader br = new BufferedReader(is);
		String s = br.readLine();
		StringBuffer sb = new StringBuffer();
		while (s != null) {// 执行循环将字符串全部取出付值给StringBuffer由StringBuffer转成STRING
			sb.append(s);
			s = br.readLine();
		}
		reString = sb.toString();
		return reString;
	}

	/**
	 * 关闭连接
	 * @param conn
	 */
	public static void close(Connection conn) {
		if (conn != null) {
			try {
				conn.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}


	/**
	 * 计算时间
	 * @param dataTime 数据时间
	 * @param hourTime 较少小时
	 * @param sdfString 返回格式
	 * @return
	 */
	public static String getTime(String dataTime, int hourTime, SimpleDateFormat sdf) {
		String dataTimeConfig = null;
		try {
			Date d1 = sdf.parse(dataTime);
			Calendar calendar = Calendar.getInstance();
			calendar.setTime(d1);
			calendar.add(Calendar.HOUR, -hourTime);
			dataTimeConfig = sdf.format(calendar.getTime());
		} catch (ParseException e) {
			e.printStackTrace();
		}
		return dataTimeConfig;
	}

	public static String getSaveRowByMapSqlStrForPostgre(Map<String, Object> dataMap,
														 String tableName) {
		List<String> cList = CreateObjectUtil.getList();
		String tag = "";
		String values = "";
		for (String key : dataMap.keySet()) {
			cList.add(key);
			if (key.equalsIgnoreCase("condition") || key.equalsIgnoreCase("index")) {//数据库关键字，需要特殊处理
				tag += "`" + key + "`" + ",";
			} else {
				tag += "\"" + key + "\",";
			}

			Object c = dataMap.get(key);
			if (c instanceof String) {
				if ("griddata".equals(key)) {//专门为postgre存储格点数据的格式准备的
					values += "ARRAY" + String.valueOf(c).replace("{", "[").replace("}", "]") + ",";
				} else {
					values += "'" + c + "',";
				}
			} else if (c instanceof PgArray) {
				values += "ARRAY" + String.valueOf(c).replace("{", "[").replace("}", "]") + ",";
			}  else if (c instanceof Timestamp || c instanceof Date) {
				values += "'" + c + "',";
			} else {
				values += c + ",";
			}
		}
		tag = tag.substring(0, tag.length() - 1);
		values = values.substring(0, values.length() - 1);
		String sql4Insert = "insert into " + tableName + " (" + tag + ") "
				+ "values (" + values + ")";
//		PrintLogSimpleComp.printLogBySystemOut(sql4Insert);
		return sql4Insert;
	}
}
