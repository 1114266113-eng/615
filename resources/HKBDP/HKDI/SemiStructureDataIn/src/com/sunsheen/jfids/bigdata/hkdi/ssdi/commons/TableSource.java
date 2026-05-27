package com.sunsheen.jfids.bigdata.hkdi.ssdi.commons;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.util.DataBaseUtil;

public class TableSource {
	


	public static List<Map<String,String>> getDatas(String sql){
		List<Map<String,String>> retList = new ArrayList<>();
		Connection conn = null;
		Statement st = null;
		ResultSet rs = null;
		try{
			conn = SessionTools.getConnect();
			st = conn.createStatement();
			rs = st.executeQuery(sql);
			ResultSetMetaData metaData = rs.getMetaData();
			Map<String,String> map = null;
			   while(rs.next()){
	                map = new HashMap<>();
	                for(int i=0,j=metaData.getColumnCount();i<j;i++){
	                    String column = metaData.getColumnName(i+1);
	                    map.put(column,rs.getString(i+1));
	                }
	                retList.add(map);
	            }
		}catch(Exception e){
			
		}finally{
			closeIgnoreException(rs);
			closeIgnoreException(st);
			closeIgnoreException(conn);
		}
		return retList;
	}
	
	public static List<Map<String,String>> getDatasWithLocal(String sql){
		List<Map<String,String>> retList = new ArrayList<>();
		Connection conn = null;
		Statement st = null;
		ResultSet rs = null;
		try{
			conn = SessionTools.getConnect();
			st = conn.createStatement();
			rs = st.executeQuery(sql);
			ResultSetMetaData metaData = rs.getMetaData();
			Map<String,String> map = null;
			   while(rs.next()){
	                map = new HashMap<>();
	                for(int i=0,j=metaData.getColumnCount();i<j;i++){
	                    String column = metaData.getColumnName(i+1);
	                    map.put(column,rs.getString(i+1));
	                }
	                retList.add(map);
	            }
		}catch(Exception e){
			
		}finally{
			closeIgnoreException(rs);
			closeIgnoreException(st);
			closeIgnoreException(conn);
		}
		return retList;
	}
	
	/**
	 * 获取 数据库表的列模型
	 * @param tableName
	 * @return
	 */
	public static Map<String,String> getColumnModel(String tableName) {
		Map<String,String> map = new HashMap<>();
		Connection conn = null;
		DatabaseMetaData metaData = null;
		ResultSet rs = null;
		int count=0;
		try {
			conn = SessionTools.getConnect();
			metaData = conn.getMetaData();
			rs=  metaData.getColumns(conn.getCatalog(), "public", tableName, null);
			while(rs.next()){
				map.put(rs.getString("COLUMN_NAME").toUpperCase(),rs.getString("TYPE_NAME"));
				// System.out.println(rs.getString("4"));
//				System.out.println(rs.getString("COLUMN_NAME"));
				// System.out.println(rs.getString("3"));
//				System.out.println(rs.getString("TABLE_NAME"));
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			closeIgnoreException(conn);
			closeIgnoreException(rs);
		}
		return map;
	}
	
	/**
	 * 获取 数据库表的列模型
	 * @param tableName
	 * @return
	 */
	public static Map<String,String> getColumnModelWith(String tableName) {
		Map<String,String> map = new HashMap<>();
		DatabaseMetaData metaData = null;
		ResultSet rs = null;
		int count=0;
		Connection conn = null;
		try {
			conn =DataBaseUtil.getConnection();
			metaData = conn.getMetaData();
			rs=  metaData.getColumns(conn.getCatalog(), "hkbp_base5.0", tableName, null);
			while(rs.next()){
				map.put(rs.getString("COLUMN_NAME").toUpperCase(),rs.getString("TYPE_NAME"));
				// System.out.println(rs.getString("4"));
//				System.out.println(rs.getString("COLUMN_NAME"));
				// System.out.println(rs.getString("3"));
//				System.out.println(rs.getString("TABLE_NAME"));
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			closeIgnoreException(conn);
			closeIgnoreException(rs);
		}
		return map;
	}

	/**
	 * 获取 数据库表的列模型
	 * @param tableName
	 * @return
	 */
	public static Map<String,String> commonGetColumnModel(String tableName,Connection conn,String schema) {
		Map<String,String> map = new HashMap<>();
		DatabaseMetaData metaData = null;
		ResultSet rs = null;
		int count=0;
		try {
			metaData = conn.getMetaData();
			rs=  metaData.getColumns(conn.getCatalog(),schema, tableName, null);
			while(rs.next()){
				map.put(rs.getString("COLUMN_NAME").toUpperCase(),rs.getString("TYPE_NAME"));
				// System.out.println(rs.getString("4"));
//				System.out.println(rs.getString("COLUMN_NAME"));
				// System.out.println(rs.getString("3"));
//				System.out.println(rs.getString("TABLE_NAME"));
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
//			closeIgnoreException(conn);
			closeIgnoreException(rs);
		}
		return map;
	}

	public static int getColumns(String tableName) {
		Connection conn = null;
		DatabaseMetaData metaData = null;
		ResultSet rs = null;
		int count=0;
		try {
			conn = SessionTools.getConnect();
			metaData = conn.getMetaData();
//			rs = metaData.getTables(conn.getCatalog(), "public", "tableName", null);
			rs=  metaData.getColumns(conn.getCatalog(), "public", tableName, null);
			while(rs.next()){
				// System.out.println(rs.getString("4"));
//				System.out.println(rs.getString("COLUMN_NAME"));
				// System.out.println(rs.getString("3"));
//				System.out.println(rs.getString("TABLE_NAME"));
				count++;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			closeIgnoreException(conn);
			closeIgnoreException(rs);
		}
		return count;
	}

	/**
	 *  获取数据库表的名称
	 * @return
	 */
	public static List<String> source() {
		List<String> retList = new ArrayList();
		Connection conn = null;
		DatabaseMetaData metaData = null;
		ResultSet rs = null;
		try {
			conn = SessionTools.getConnect();
			metaData = conn.getMetaData();
			rs = metaData.getTables(null, "public", "%",new String[]{"TABLE"} );
			while (rs.next()) {
				retList.add(rs.getString("TABLE_NAME"));
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			closeIgnoreException(conn);
			closeIgnoreException(rs);
		}
		return retList;
	}

	private static void closeIgnoreException(AutoCloseable c) {
		if (c != null) {
			try {
				c.close();
			} catch (Exception e) {
				e.printStackTrace();
			}
		}

	}
}
