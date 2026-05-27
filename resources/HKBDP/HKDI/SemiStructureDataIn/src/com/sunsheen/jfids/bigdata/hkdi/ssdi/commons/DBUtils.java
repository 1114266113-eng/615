package com.sunsheen.jfids.bigdata.hkdi.ssdi.commons;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.sunsheen.jfids.util.DataBaseUtil;

public class DBUtils {

	public static void main(String[] args) throws ParseException {
		String date = "2009-08-12 11:29:48.0sas";
		java.util.Date d = sdf.parse(date);
		System.out.println(sdf.format(d));
	}

	private static SimpleDateFormat sdf = new SimpleDateFormat(
			"yyyy-MM-dd HH:mm:ss");
	private static SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd");
	private static SimpleDateFormat sdf3 = new SimpleDateFormat(
			"yyyy/MM/dd HH:mm:ss");
	private static SimpleDateFormat sdf4 = new SimpleDateFormat("yyyy/MM/dd");

	private static SimpleDateFormat time1 = new SimpleDateFormat(
			"HH:mm:ss");
	private static SimpleDateFormat time2 = new SimpleDateFormat("HH-mm-ss");
 
	/**
	 * 测试阶段
	 * 
	 * @param dataMap
	 * @param tableName
	 * @return
	 * @throws SQLException
	 */
	public static Map<String, Object> commonInsertByKeys(
			List<Map<String, Object>> dataList, Connection conn,
			String tableName, String schema) throws SQLException {
		Map<String, Object> retMap = new HashMap<>();
		boolean flag;
		PreparedStatement pstm = null;
		Map<String, String> columnModel = TableSource.commonGetColumnModel(
				tableName, conn, schema);
		List<String> keyList = new ArrayList<>();
		if (columnModel == null || columnModel.size() == 0) {
			DatabaseMetaData meta = conn.getMetaData();
			retMap.put("errors", "目标数据库连接异常：" + meta.getURL());
			retMap.put("flag", false);
			return retMap;
		}
		for (Map.Entry<String, String> m : columnModel.entrySet()) {
			keyList.add(m.getKey());
		}
		StringBuilder index = new StringBuilder("?");
		StringBuilder colums = new StringBuilder(keyList.get(0));
		for (int i = 1, j = keyList.size(); i < j; i++) {
			index.append(",?");
			colums.append("," + keyList.get(i) + "");
		}
		String sql = "insert into " + schema + "." + tableName + "("
				+ colums.toString() + ")" + " values (" + index.toString()
				+ ")";
		System.out.println("sql: " + sql);
		String uniqueKey1 = tableName.toUpperCase() + "_ID";
		String uniqueKey2 = tableName.toUpperCase() + "TAB_ID";
		int success = 0;
		/*
		 * try { DatabaseMetaData meta = conn.getMetaData();
		 * System.out.println("String url : " + meta.getURL());
		 * System.out.println(meta.getUserName());
		 * System.out.println(meta.getDriverName()); } catch (SQLException e1) {
		 * // TODO 自动生成的 catch 块 e1.printStackTrace(); }
		 */
		try {
			conn.setAutoCommit(false);
			pstm = conn.prepareStatement(sql);
			for (int m = 0, n = dataList.size(); m < n; m++) {

				Map<String, Object> dataMap = dataList.get(m);
				// System.out.println("-----------------");
				// System.out.println(dataMap.toString());
				dataMap = transMapToUpper(dataMap);
				for (int i = 0, j = keyList.size(); i < j; i++) {
					String key = keyList.get(i);
					/*
					 * if(key.equals("MES_PART_INFO_ID")){ System.out.println(
					 * ">>>>>>>>>>>>>>>>>>>>. MES_PART_INFO_ID ： "
					 * +dataMap.get(key)); }
					 */
					String col = columnModel.get(key).toUpperCase();
					// System.out.println(key+" | "+dataMap.get(key)+" | "+columnModel.get(key).toUpperCase()
					// );
					if (dataMap.containsKey(key)) {
						Object storeVal = dataMap.get(key);
						if (storeVal != null) {
							if (storeVal.toString().trim().length() == 0) {
								storeVal = null;
							}
						}
						if (storeVal == null) {
							if (key.equals(uniqueKey1)
									|| key.equals(uniqueKey2)) {
								pstm.setObject(i + 1, UUID.randomUUID()
										.toString().replaceAll("-", ""));
							} else {
								pstm.setObject(i + 1, storeVal);
							}
							continue;
						}
						switch (columnModel.get(key).toUpperCase()) {
						case "CHAR":
						case "TEXT":
						case "VARCHAR":
							storeVal = storeVal.toString();
							break;
						case "INT8":
							if (storeVal instanceof Long) {

							} else if (storeVal instanceof String) {
								try {
									storeVal = Long.parseLong(storeVal
											.toString());
								} catch (Exception e) {
									System.out.println(storeVal
											+ "  转换为 long时异常,因此入库为 null ");
									storeVal = null;
								}
							} else {
								storeVal = null;
							}
							break;
						case "INT4":
							if (storeVal instanceof Integer) {

							} else if (storeVal instanceof String) {
								try {
									storeVal = Integer.parseInt(storeVal
											.toString());
								} catch (Exception e) {
									System.out.println(storeVal
											+ "  转换为 int时异常,因此入库为 null ");
									storeVal = null;
								}
							} else {
								storeVal = null;
							}
							break;
						case "INT2":
							if (storeVal instanceof Short) {

							} else if (storeVal instanceof String) {
								try {
									storeVal = Short.parseShort(storeVal
											.toString());
								} catch (Exception e) {
									System.out.println(storeVal
											+ "  转换为 Short时异常,因此入库为 null ");
									storeVal = null;
								}
							} else {
								storeVal = null;
							}
							break;
						case "REAL":
						case "DECIMAL":
						case "FLOAT8":
						case "FLOAT4":
						case "NUMERIC":
							if (Double.class.isAssignableFrom(storeVal
									.getClass())) {

							} else if (String.class.isAssignableFrom(storeVal
									.getClass())) {
								try {
									storeVal = Double.parseDouble(storeVal
											.toString());
								} catch (Exception e) {
									System.out.println(storeVal
											+ "  转换为 double时异常,因此入库为 null ");
									storeVal = null;
								}
							} else {
								storeVal = null;
							}
							break;
						case "DATE":
							if (java.sql.Date.class.isAssignableFrom(storeVal
									.getClass())) {

							} else if (java.util.Date.class
									.isAssignableFrom(storeVal.getClass())) {
								java.util.Date tmp = (java.util.Date) storeVal;
								storeVal = new Date(tmp.getTime());
							} else if (String.class.isAssignableFrom(storeVal
									.getClass())) {
								String strs = (String) storeVal;
								if (strs.matches("\\d{4}-\\d{1,2}-\\d{1,2}\\s+\\d{1,2}:\\d{1,2}:\\d{1,2}.*")) {
									storeVal = new Date(sdf.parse(strs)
											.getTime());
								} else if (strs
										.matches("\\d{4}-\\d{1,2}-\\d{1,2}")) {
									storeVal = new Date(sdf2.parse(strs)
											.getTime());
								} else if (strs
										.matches("\\d{4}/\\d{1,2}/\\d{1,2}\\s+\\d{1,2}:\\d{1,2}:\\d{1,2}.*")) {
									storeVal = new Date(sdf3.parse(strs)
											.getTime());
								} else if (strs
										.matches("\\d{4}/\\d{1,2}/\\d{1,2}")) {
									storeVal = new Date(sdf4.parse(strs)
											.getTime());
								} else {
									storeVal = null;
								}
							} else {
								storeVal = null;
							}

							break;

						case "TIMESTAMP":
							// System.out.println(">>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>> timestamp "
							// + storeVal.getClass());
							if (java.sql.Timestamp.class
									.isAssignableFrom(storeVal.getClass())) {

							} else if (java.util.Date.class
									.isAssignableFrom(storeVal.getClass())) {
								java.util.Date tmp = (java.util.Date) storeVal;
								storeVal = new Timestamp(tmp.getTime());
							} else if (String.class.isAssignableFrom(storeVal
									.getClass())) {
								// System.out.println(key+" | "+dataMap.get(key)+" | "+columnModel.get(key)
								// +" | TIMESTAMP String" );
								if (storeVal != null) {
									String strs = (String) storeVal;
									// System.out.println(strs);
									if (strs.matches("\\d{4}-\\d{1,2}-\\d{1,2}\\s+\\d{1,2}:\\d{1,2}:\\d{1,2}.*")) {
										storeVal = new Timestamp(sdf
												.parse(strs).getTime());
									} else if (strs
											.matches("\\d{4}-\\d{1,2}-\\d{1,2}")) {
										storeVal = new Timestamp(sdf2.parse(
												strs).getTime());
									} else if (strs
											.matches("\\d{4}/\\d{1,2}/\\d{1,2}\\s+\\d{1,2}:\\d{1,2}:\\d{1,2}.*")) {
										storeVal = new Timestamp(sdf3.parse(
												strs).getTime());
									} else if (strs
											.matches("\\d{4}/\\d{1,2}/\\d{1,2}")) {
										storeVal = new Timestamp(sdf4.parse(
												strs).getTime());
									} else {
										storeVal = null;
									}
								}
							} else {
								storeVal = null;
							}
							break;
						case "TIME":
							if(storeVal instanceof Time){
								
							}else if(storeVal instanceof java.util.Date){
								java.util.Date tmp = (java.util.Date) storeVal;
								storeVal = new Time(tmp.getTime());
							}else if(storeVal instanceof String) {
								String strs = (String) storeVal;
								if(strs.matches("\\d{1,2}:\\d{1,2}:\\d{1,2}")){
									storeVal = new Time(time1.parse(strs).getTime());
								}else if (strs.matches("\\d{4}-\\d{1,2}-\\d{1,2}\\s+\\d{1,2}:\\d{1,2}:\\d{1,2}.*")) {
									storeVal = new Time(sdf.parse(strs).getTime());
								}else if (strs.matches("\\d{4}/\\d{1,2}/\\d{1,2}\\s+\\d{1,2}:\\d{1,2}:\\d{1,2}.*")) {
									storeVal = new Time(sdf3.parse(strs).getTime());
								} else {
									storeVal = null;
								}
							}else{
								storeVal = null;
							}
							break;
						case "BYTEA":
							if (byte[].class.isAssignableFrom(storeVal
									.getClass())) {
							} else if (String.class.isAssignableFrom(storeVal
									.getClass())) {
								storeVal = storeVal.toString().getBytes();
							} else {
								storeVal = null;
							}
							break;
						case "BIT":
							if (byte[].class.isAssignableFrom(storeVal
									.getClass())) {
							} else if (String.class.isAssignableFrom(storeVal
									.getClass())) {
								storeVal = storeVal.toString().getBytes();
							} else {
								storeVal = null;
							}
							break;
						}
						pstm.setObject(i + 1, storeVal);
					} else if (key.equals(uniqueKey1) || key.equals(uniqueKey2)) {
						pstm.setObject(i + 1, UUID.randomUUID().toString()
								.replaceAll("-", ""));
					} else {
						pstm.setObject(i + 1, null);
					}

				}
				pstm.addBatch();
				if ((m + 1) % 1000 == 0) {
					int[] batchs = pstm.executeBatch();
					success += batchs.length;
					/*
					 * for (int i = 0; i < batchs.length; i++) { if (batchs[i]
					 * == 1) { success++; } }
					 */
					conn.commit();
					pstm.clearBatch();
				}
			}
			int[] batchs = pstm.executeBatch();
			success += batchs.length;
			/*
			 * for (int i = 0; i < batchs.length; i++) { if (batchs[i] == 1) {
			 * success++; } }
			 */
			if (success > 0) {
				flag = true;
				retMap.put("flag", true);
			} else {
				retMap.put("errors", "数据入库异常：0条记录入库");
				retMap.put("flag", false);
			}
			conn.commit();
			conn.setAutoCommit(true);
		} catch (Exception e) {
			e.printStackTrace();
			if (e.getMessage().length() > 100) {
				retMap.put("errors", "数据入库异常： 信息量太大无法展示，详细请看日志");
			} else {
				retMap.put("errors", "数据入库异常：" + e.getMessage());
			}
			retMap.put("flag", false);
		} finally {
			// closeIgnoreException(conn);
			closeIgnoreException(pstm);
		}
		return retMap;
	}

	/*
	 * public static java.util.Date strToDate(String strs){ if
	 * (strs.matches("\\d{4}-\\d{1,2}-\\d{1,2}\\s+\\d{1,2}:\\d{1,2}:\\d{1,2}.*"
	 * )) { return sdf.parse(strs); } else if
	 * (strs.matches("\\d{4}-\\d{1,2}-\\d{1,2}")) { return sdf2.parse(strs); }
	 * else if
	 * (strs.matches("\\d{4}/\\d{1,2}/\\d{1,2}\\s+\\d{1,2}:\\d{1,2}:\\d{1,2}.*"
	 * )) { return sdf3.parse(strs); } else if
	 * (strs.matches("\\d{4}/\\d{1,2}/\\d{1,2}")) { return sdf4.parse(strs); }
	 * else { storeVal = null; } }
	 */
	/**
	 * 测试阶段
	 * 
	 * @param dataMap
	 * @param tableName
	 * @return
	 */
	public static boolean insertByKeys(List<Map<String, Object>> dataList,
			String tableName) {
		boolean flag = false;
		Connection conn = null;
		PreparedStatement pstm = null;
		Map<String, String> columnModel = TableSource.getColumnModel(tableName);
		List<String> keyList = new ArrayList<>();
		if (columnModel == null || columnModel.size() == 0) {
			return false;
		}
		for (Map.Entry<String, String> m : columnModel.entrySet()) {
			keyList.add(m.getKey());
		}
		StringBuilder index = new StringBuilder("?");
		StringBuilder colums = new StringBuilder(keyList.get(0));
		for (int i = 1, j = keyList.size(); i < j; i++) {
			index.append(",?");
			colums.append("," + keyList.get(i) + "");
		}
		String sql = "insert into " + tableName + "(" + colums.toString() + ")"
				+ " values (" + index.toString() + ")";
		System.out.println("sql: " + sql);
		int success = 0;
		try {
			conn = SessionTools.getConnect();
			conn.setAutoCommit(false);
			pstm = conn.prepareStatement(sql);
			for (int m = 0, n = dataList.size(); m < n; m++) {
				Map<String, Object> dataMap = dataList.get(m);
				// System.out.println("-----------------");
				// System.out.println(dataMap.toString());
				dataMap = transMapToUpper(dataMap);
				for (int i = 0, j = keyList.size(); i < j; i++) {
					String key = keyList.get(i);
					String col = columnModel.get(key).toUpperCase();
					// System.out.println(i+"-"+key+"-"+dataMap.get(key)+"-"+columnModel.get(key));
					if (dataMap.containsKey(key)) {
						Object storeVal = dataMap.get(key);
						switch (columnModel.get(key).toUpperCase()) {
						case "VARCHAR":
							break;
						case "NUMERIC":
							storeVal = storeVal == null ? null : Double
									.parseDouble(dataMap.get(key).toString());
							break;
						case "DATE":
							storeVal = storeVal == null ? null
									: (java.sql.Date) dataMap.get(key);
							break;
						case "TIMESTAND":
							storeVal = storeVal == null ? null
									: (java.sql.Date) dataMap.get(key);
							break;
						default:
							break;
						}
						pstm.setObject(i + 1, storeVal);
					} else {
						pstm.setString(i + 1, null);
					}
				}
				pstm.addBatch();
				if ((m + 1) % 1000 == 0) {
					int[] batchs = pstm.executeBatch();
					success = success + batchs.length;
					conn.commit();
					pstm.clearBatch();
				}
			}
			int[] batchs = pstm.executeBatch();
			success = success + batchs.length;
			if (success > 0) {
				flag = true;
			}
			conn.commit();
			conn.setAutoCommit(true);
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			closeIgnoreException(conn);
			closeIgnoreException(pstm);
		}
		return flag;
	}

	/**
	 * 测试阶段
	 * 
	 * @param dataMap
	 * @param tableName
	 * @return
	 */
	public static boolean insertByKeysWith(List<Map<String, Object>> dataList,
			String tableName) {
		boolean flag = false;
		Connection conn = null;
		PreparedStatement pstm = null;
		Map<String, String> columnModel = TableSource
				.getColumnModelWith(tableName);
		List<String> keyList = new ArrayList<>();
		if (columnModel == null || columnModel.size() == 0) {
			return false;
		}
		for (Map.Entry<String, String> m : columnModel.entrySet()) {
			keyList.add(m.getKey());
		}
		StringBuilder index = new StringBuilder("?");
		StringBuilder colums = new StringBuilder(keyList.get(0));
		for (int i = 1, j = keyList.size(); i < j; i++) {
			index.append(",?");
			colums.append("," + keyList.get(i) + "");
		}
		String sql = "insert into " + tableName + "(" + colums.toString() + ")"
				+ " values (" + index.toString() + ")";
		System.out.println("sql: " + sql);
		int success = 0;
		try {
			conn = DataBaseUtil.getConnection();
			conn.setAutoCommit(false);
			pstm = conn.prepareStatement(sql);
			for (int m = 0, n = dataList.size(); m < n; m++) {
				Map<String, Object> dataMap = dataList.get(m);
				// System.out.println("-----------------");
				// System.out.println(dataMap.toString());
				dataMap = transMapToUpper(dataMap);
				for (int i = 0, j = keyList.size(); i < j; i++) {
					String key = keyList.get(i);
					String col = columnModel.get(key).toUpperCase();
					// System.out.println(i+"-"+key+"-"+dataMap.get(key)+"-"+columnModel.get(key));
					if (dataMap.containsKey(key)) {
						Object storeVal = dataMap.get(key);
						switch (columnModel.get(key).toUpperCase()) {
						case "VARCHAR":
							break;
						case "NUMERIC":
							storeVal = storeVal == null ? null : Double
									.parseDouble(dataMap.get(key).toString());
							break;
						case "DATE":
							storeVal = storeVal == null ? null
									: (java.sql.Date) dataMap.get(key);
							break;
						case "TIMESTAND":
							storeVal = storeVal == null ? null
									: (java.sql.Date) dataMap.get(key);
							break;
						default:
							break;
						}
						pstm.setObject(i + 1, storeVal);
					} else {
						pstm.setString(i + 1, null);
					}
				}
				pstm.addBatch();
				if ((m + 1) % 1000 == 0) {
					int[] batchs = pstm.executeBatch();
					success = success + batchs.length;
					conn.commit();
					pstm.clearBatch();
				}
			}
			int[] batchs = pstm.executeBatch();
			success = success + batchs.length;
			if (success > 0) {
				flag = true;
			}
			conn.commit();
			conn.setAutoCommit(true);
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			closeIgnoreException(conn);
			closeIgnoreException(pstm);
		}
		return flag;
	}

	private static Map<String, Object> transMapToUpper(Map<String, Object> map) {
		Map<String, Object> retMap = new HashMap<>();
		for (String s : map.keySet()) {
			retMap.put(s.toUpperCase(), map.get(s));
		}
		return retMap;
	}

	public static boolean insertByIndexs(List<Map<String, Object>> dataList,
			String tableName) {
		boolean flag = false;
		Connection conn = null;
		PreparedStatement pstm = null;
		int columns = TableSource.getColumns(tableName);
		int success = 0;
		StringBuilder index = new StringBuilder("?");
		for (int i = 1; i < columns; i++) {
			index.append(",?");
		}
		String sql = "insert into " + tableName + " values ("
				+ index.toString() + ")";
		System.out.println("sql: " + sql);
		try {
			conn = SessionTools.getConnect();
			conn.setAutoCommit(false);
			pstm = conn.prepareStatement(sql);
			for (int i = 0, j = dataList.size(); i < j; i++) {
				Map<String, Object> dataMap = dataList.get(i);
				for (int k = 0; k < columns; k++) {
					pstm.setString(k + 1, dataMap.get(k + "") + "");
				}
				pstm.addBatch();
				if ((i + 1) % 1000 == 0) {
					int[] batchs = pstm.executeBatch();
					success = success + batchs.length;
					conn.commit();
					pstm.clearBatch();
				}
			}
			int[] batchs = pstm.executeBatch();
			success = success + batchs.length;
			if (success > 0) {
				flag = true;
			}
			conn.commit();
			conn.setAutoCommit(true);
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			closeIgnoreException(conn);
			closeIgnoreException(pstm);
		}
		return flag;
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
