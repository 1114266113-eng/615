package com.sunsheen.hearken.common.commondb;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.apache.hadoop.hbase.TableName;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.bigdata.hbase.common.HBaseConnection;
import com.sunsheen.jfids.bigdata.hbase.common.PhoenixConnection;
import com.sunsheen.jfids.bigplus.common.connection.ConnectionConfig;
import com.sunsheen.jfids.bigplus.common.connection.ConnectionUtils;

import edu.emory.mathcs.backport.java.util.Collections;

@Name("com.sunsheen.hearken.common.commondb.CommonDBUtils")
public class CommonDBUtils {

	public static final String DATABASE_TYPE_ORACLE = "ORACLE";
	public static final String DATABASE_TYPE_MYSQL = "MYSQL";
	public static final String DATABASE_TYPE_SQLSERVER = "SQLSERVER";
	public static final String DATABASE_TYPE_POSTGRESQL = "POSTGRESQL";
	public static final String DATABASE_TYPE_HIVE = "HIVE";
	public static final String DATABASE_TYPE_HBASE = "HBASE";
	public static final String DATABASE_TYPE_KBDB = "KBDB";

	// public ConnectionConfig c_config = null;
	public Connection conn = null;

	/**
	 * 测试连接
	 * 
	 * @throws Exception
	 */
	@WebRemote
	public HashMap<String, Object> getConnection(
			HashMap<String, Object> formData) throws Exception {
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		try {
			conn = getDBConnection(formData);
			if (conn != null) {
				retMap.put("retcode", 1);
				retMap.put("retmsg", "连接成功！");
			} else {
				retMap.put("retcode", 0);
				retMap.put("retmsg", "连接失败 ");
			}
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "连接失败,失败原因 " + e.getMessage());
		} finally {
			returnConnection();
		}
		return retMap;
	}

	/**
	 * 获得连接池中的对应的连接
	 * 
	 * @param dbData
	 * @return
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 * @throws ClassNotFoundException
	 * @throws SQLException
	 */
	public Connection getDBConnection(HashMap dbData)
			throws InstantiationException, IllegalAccessException,
			ClassNotFoundException, SQLException {
		return getDBConnectionByConfig(dbData);
	}

	public org.apache.hadoop.hbase.client.Connection getHBaseConnection(
			HashMap dbData) throws InstantiationException,
			IllegalAccessException, ClassNotFoundException, SQLException {
		Map map = new HashMap<String, Object>();
		map.put("hbase.zookeeper.property.clientPort",
				dbData.get("db_server_port").toString());
		map.put("hbase.zookeeper.quorum", dbData.get("db_server_ip").toString());
		map.put("zookeeper.znode.parent", dbData.get("database_name")
				.toString());
		System.setProperty("zookeeper.sasl.client", "false");
		try {
			return new HBaseConnection().connect(map);
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	public Connection getPhoenixConnection(HashMap dbData)
			throws InstantiationException, IllegalAccessException,
			ClassNotFoundException, SQLException {
		System.setProperty("zookeeper.sasl.client", "false");
		return new PhoenixConnection("jdbc:phoenix:"
				+ dbData.get("db_server_ip") + ":"
				+ dbData.get("db_server_port") + ":"
				+ dbData.get("database_name")).getConnection();
	}

	public String getUrl(HashMap dbData) {
		String url = "";
		if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(dbData
				.get("database_type"))
				&& "SSID".equals(dbData.get("connect_method"))) {
			url = "jdbc:oracle:" + "thin:@" + dbData.get("db_server_ip") + ":"
					+ dbData.get("db_server_port") + ":"
					+ dbData.get("database_name");
		} else if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(dbData
				.get("database_type"))
				&& "SERVICE_NAME".equals(dbData.get("connect_method"))) {
			url = "jdbc:oracle:" + "thin:@" + dbData.get("db_server_ip") + ":"
					+ dbData.get("db_server_port") + "/"
					+ dbData.get("database_name");
		} else if (CommonDBUtils.DATABASE_TYPE_MYSQL.equals(dbData
				.get("database_type"))) {
			url = "jdbc:mysql:" + "//" + dbData.get("db_server_ip") + ":"
					+ dbData.get("db_server_port") + "/"
					+ dbData.get("database_name");
		} else if (CommonDBUtils.DATABASE_TYPE_SQLSERVER.equals(dbData
				.get("database_type"))) {
			url = "jdbc:microsoft:sqlserver://" + dbData.get("db_server_ip")
					+ ":" + dbData.get("db_server_port") + ";DatabaseName="
					+ dbData.get("database_name");
		} else if (CommonDBUtils.DATABASE_TYPE_POSTGRESQL.equals(dbData
				.get("database_type"))) {
			url = "jdbc:postgresql://" + dbData.get("db_server_ip") + ":"
					+ dbData.get("db_server_port") + "/"
					+ dbData.get("database_name");
		} else if (CommonDBUtils.DATABASE_TYPE_HIVE.equals(dbData
				.get("database_type"))) {
			url = "jdbc:mysql:" + "//" + dbData.get("db_server_ip") + ":"
					+ dbData.get("db_server_port") + "/"
					+ dbData.get("database_name");
		} else if (CommonDBUtils.DATABASE_TYPE_KBDB.equals(dbData
				.get("database_type"))) {
			url = "jdbc:kingbase8:" + "//" + dbData.get("db_server_ip") + ":"
					+ dbData.get("db_server_port") + "/"
					+ dbData.get("database_name");
		}
		System.out.println("the url =" + url);
		return url;
	}

	/**
	 * 关闭连接
	 * 
	 * @throws Exception
	 */
	public void returnConnection() throws Exception {
		if (conn != null) {
			conn.close();
		}
		// ConnectionUtils.returnConnection(c_config, conn);
	}

	/**
	 * 获得所选择源数据库的表信息
	 * 
	 * @param formData
	 * @return
	 * @throws Exception
	 */
	@WebRemote
	public List<Map<String, Object>> getFields(HashMap<String, Object> formData)
			throws Exception {
		List<Map<String, Object>> list = new ArrayList();
		try {
			if (!"HBASE".equals(formData.get("database_type"))) {
				conn = getDBConnection(formData);
				DatabaseMetaData meta = conn.getMetaData();
				String[] types = { "TABLE" };
				ResultSet rs = null;
				PreparedStatement pre = null;
				if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(formData
						.get("database_type"))) {
					String getTableSql = "select '1'as a,'2' as b,table_name from user_tables";
					try {
						pre = conn.prepareStatement(getTableSql);
						rs = pre.executeQuery();
					} catch (Exception e) {
						e.printStackTrace();
					}
				} else if ("HIVE".equals(formData.get("database_type"))) {
					String getTableSql = "select '1'as a,'2' as b,tbl_name from TBLS";
					try {
						pre = conn.prepareStatement(getTableSql);
						rs = pre.executeQuery();
					} catch (Exception e) {
						e.printStackTrace();
					}
				} else {
					rs = meta.getTables(null, null, "%", types);
				}
				while (rs.next()) {
					Map<String, Object> param = new HashMap<String, Object>();
					param.put("code", rs.getString(3));
					param.put("text", rs.getString(3));
					list.add(param);
				}
				if (list != null && list.size() > 0) {
					Collections.sort(list, new Comparator<Map>() {

						@Override
						public int compare(Map m1, Map m2) {
							int ret = 0;
							ret = m1.get("code").toString()
									.compareTo(m2.get("code").toString());
							return ret;
						}

					});
				}
			} else if ("PHOENIX".equals(formData.get("database_type"))) {
				conn = getPhoenixConnection(formData);
				DatabaseMetaData meta = conn.getMetaData();
				String[] types = { "TABLE" };
				ResultSet rs = null;
				PreparedStatement pre = null;
				if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(formData
						.get("database_type"))) {
					String getTableSql = "select '1'as a,'2' as b,table_name from user_tables";
					try {
						pre = conn.prepareStatement(getTableSql);
						rs = pre.executeQuery();
					} catch (Exception e) {
						e.printStackTrace();
					}
				} else {
					rs = meta.getTables(null, null, "%", types);
				}
				while (rs.next()) {
					Map<String, Object> param = new HashMap<String, Object>();
					param.put("code", rs.getString(3));
					param.put("text", rs.getString(3));
					list.add(param);
				}
			} else {
				org.apache.hadoop.hbase.client.Connection hbaseConn = getHBaseConnection(formData);
				try {
					TableName[] listTableNamesByNamespace = hbaseConn
							.getAdmin().listTableNamesByNamespace("default");
					String tableNameString = "";
					for (TableName tableName : listTableNamesByNamespace) {
						if (!tableName.isSystemTable()) {
							Map map = new HashMap<String, Object>();
							map.put("code", tableName.getNameAsString());
							map.put("text", tableName.getNameAsString());
							list.add(map);
						}
					}
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			// System.out.println("list:" + list);
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			returnConnection();
		}
		return list;
	}

	/**
	 * 获得指定的表的字段信息
	 * 
	 * @param datas
	 * @return
	 * @throws Exception
	 */

	@WebRemote
	public List<Map<String, Object>> getDatas(HashMap<String, Object> datas)
			throws Exception {
		// System.out.println("getDatas()=" + datas);
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		List<Map<String, Object>> ResultList = new ArrayList<Map<String, Object>>();
		try {
			conn = getDBConnection(datas);
			DatabaseMetaData dbMeta = conn.getMetaData();

			// 得到数据表的主键 （ID）
			ResultSet pkRSet;
			//
			if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(datas
					.get("database_type"))) {
				String getPrimarySql = "select cu.* from user_cons_columns cu, user_constraints au where cu.constraint_name = au.constraint_name "
						+ "and au.constraint_type = 'P' and au.table_name = '"
						+ datas.get("dbTableId") + "'";
				pkRSet = conn.prepareStatement(getPrimarySql).executeQuery();
			} else {
				pkRSet = dbMeta.getPrimaryKeys(null, null,
						datas.get("dbTableId").toString());
			}
			List<Map<String, Object>> pkResult = new ArrayList<Map<String, Object>>();

			int i = 0;
			while (pkRSet.next()) {
				Map<String, Object> param = new HashMap<String, Object>();

				param.put("pk", pkRSet.getObject(4).toString());
				pkResult.add(i, param);
				i++;
			}
			// System.out.println("===============================" + pkResult);
			int m = 0;
			ResultSet res = null;
			;
			// if("1".equals(datas.get("type"))){
			if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(datas
					.get("database_type"))) {
				String getColumnSql = "select t.*,t.data_type as TYPE_NAME,t.data_length as COLUMN_SIZE,c.COMMENTS as REMARKS "
						+ "from user_tab_columns t,user_col_comments c where t.table_name = c.table_name "
						+ "and t.column_name = c.column_name and t.table_name = '"
						+ datas.get("dbTableId") + "'";
				res = conn.prepareStatement(getColumnSql).executeQuery();
			} else if (CommonDBUtils.DATABASE_TYPE_MYSQL.equals(datas
					.get("database_type"))) {// MYSQL
				// ---------------此处因为数据字典与表本身的定义不一致，故采用sql语句拆分的方法
				String getColumnSql = " select "
						+ " a.TABLE_NAME,  "
						+ " a.COLUMN_NAME, "
						+ " a.data_type as TYPE_NAME, "
						+ " (case when a.leftk = 0 then null else (case when a.douhao = 0 then substr(a.column_type,a.leftk+1,a.rightk-a.leftk-1) else substr(a.column_type,a.leftk+1,a.douhao-a.leftk-1) end)end) as COLUMN_SIZE, "
						+ " (case when a.leftk = 0 then null else (case when a.douhao = 0 then substr(a.column_type,a.leftk+1,a.rightk-a.leftk-1) else substr(a.column_type,a.leftk+1,a.douhao-a.leftk-1) end)end) as DATA_PRECISION, "
						+ " (case when a.leftk = 0 then null else (case when a.douhao = 0 then null else substr(a.column_type,douhao+1,a.rightk-a.douhao-1) end)end)  as DATA_SCALE, "
						+ " a.column_comment as REMARKS " + " from (SELECT "
						+ " 	isc.*, "
						+ " 	instr(isc.column_type, '(') AS leftk, "
						+ " 	instr(isc.column_type, ')') AS rightk, "
						+ " 	instr(isc.column_type, ',') AS douhao " + " FROM "
						+ " 	information_schema.COLUMNS isc " + " WHERE "
						+ " 	isc.table_schema = '"
						+ datas.get("database_name").toString().toLowerCase()
						+ "' " + " AND isc.table_name = '"
						+ datas.get("dbTableId").toString().toLowerCase()
						+ "')a ";

				res = conn.prepareStatement(getColumnSql).executeQuery();
			}
			else if (CommonDBUtils.DATABASE_TYPE_KBDB.equals(datas
					.get("database_type"))) {// MYSQL
				// ---------------此处因为数据字典与表本身的定义不一致，故采用sql语句拆分的方法
				String getColumnSql = "SELECT table_name , column_name , "
						+ "(SELECT description  FROM pg_catalog.pg_description  JOIN pg_catalog.pg_attribute ON attrelid = objoid AND attnum = objsubid "
						+"WHERE attname = columns.column_name AND attrelid = (SELECT oid FROM pg_catalog.pg_class WHERE relname = '"
						+datas.get("dbTableId").toString().toLowerCase()
						+ "' limit 1)) AS remarks,data_type AS type_name,character_maximum_length AS column_size,0 as data_scale,0 as data_precision"
						+" FROM information_schema.columns WHERE table_name = '"
						+datas.get("dbTableId").toString().toLowerCase()
						+"' and table_schema = '"+datas.get("database_name").toString().toLowerCase()+"'";

				res = conn.prepareStatement(getColumnSql).executeQuery();
			}

			while (res.next()) {
				String tableName = res.getString("table_name");// 表名
				String columnName = res.getString("column_name");// 列名
				String dataTypeName = res.getString("type_name");// 字段类型名称
				int columnSize = res.getInt("column_size");// 列大小
				int columnPrecision = res.getInt("data_precision");
				int columnScale = res.getInt("data_scale");// 列精度(小数点)
				String remarks = res.getString("remarks");// 列描述

				// 对描述需要进行处理。过滤掉特殊字符

				if (remarks == null) {
					remarks = columnName;
				} else {
					String regEx = "[`~!@#$%^&*()+=|{}':;'\\[\\].<>/?~！@#￥%……&*（）——+|{}【】‘；：”“’。，、？]";
					Pattern p = Pattern.compile(regEx);
					remarks = p.matcher(remarks).replaceAll("").trim();
				}
				String ispk = "00";// 是否是主键
				for (int j = 0; j < pkResult.size(); j++) {
					Map<String, Object> param = new HashMap<String, Object>();
					param = pkResult.get(j);
					if (columnName.equals(param.get("pk").toString())) {
						ispk = "01";
					}
				}
				Map<String, Object> resultMap = new HashMap<String, Object>();
				resultMap.put("tablename_en", tableName);
				resultMap.put("name_item", columnName);
				resultMap.put("ispk", ispk);
				resultMap.put("datatype", dataTypeName);
				resultMap.put("length", columnSize);
				resultMap.put("columnScale", columnScale);
				resultMap.put("columnPrecision", columnPrecision);
				resultMap.put("remarks", remarks);

				ResultList.add(m, resultMap);
				m++;
			}

			// System.out.println(ResultList);
			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息或表名有误 ");
		} finally {
			returnConnection();
		}
		// 将结果和返回信息存放在一个list中
		Map<String, Object> resultAllMap = new HashMap<String, Object>();
		List<Map<String, Object>> resultAllList = new ArrayList<Map<String, Object>>();

		resultAllMap.put("retInfo", retMap);
		resultAllMap.put("resultInfo", ResultList);
		resultAllList.add(0, resultAllMap);
		// System.out.println(resultAllList);

		return resultAllList;
	}

	@WebRemote
	public List<Map<String, Object>> getDatasCombo(HashMap<String, Object> datas)
			throws Exception {
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		List<Map<String, Object>> ResultList = new ArrayList<Map<String, Object>>();
		try {
			conn = getDBConnection(datas);
			DatabaseMetaData dbMeta = conn.getMetaData();

			ResultSet res;
			if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(datas
					.get("database_type"))) {
				res = dbMeta.getColumns(null, datas.get("db_username")
						.toString().toUpperCase(), datas.get("dbTableId")
						.toString(), "%");
			} else {
				res = dbMeta.getColumns(null, null, datas.get("dbTableId")
						.toString(), "%");
			}

			while (res.next()) {
				String tableName = res.getString("TABLE_NAME");// 表名
				String columnName = res.getString("COLUMN_NAME");// 列名
				String dataTypeName = res.getString("TYPE_NAME");// 字段类型名称
				int columnSize = res.getInt("COLUMN_SIZE");// 列大小
				String remarks = res.getString("REMARKS");// 列描述

				if (remarks == null) {
					remarks = columnName;
				}

				Map<String, Object> resultMap = new HashMap<String, Object>();

				// 过滤掉非时间类型字段
				if (dataTypeName.toUpperCase().equals("DATE")
						|| dataTypeName.toUpperCase().equals("DATETIME")
						|| dataTypeName.toUpperCase().equals("TIMESTAMP")) {
					resultMap.put("code", columnName);
					resultMap.put("text", columnName + "[" + remarks + "]["
							+ dataTypeName + "(" + columnSize + ")]");

					ResultList.add(resultMap);
				}

			}

			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息或表名有误 ");
		} finally {
			returnConnection();
		}

		return ResultList;
	}

	@WebRemote
	public List<Map<String, Object>> getSourceFields(
			HashMap<String, Object> datas) throws Exception {
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		List<Map<String, Object>> ResultList = new ArrayList<Map<String, Object>>();
		try {
			conn = getDBConnection(datas);
			DatabaseMetaData dbMeta = conn.getMetaData();
			ResultSet res;
			if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(datas
					.get("database_type"))) {
				res = dbMeta.getColumns(null, datas.get("db_username")
						.toString().toUpperCase(), datas.get("dbTableId")
						.toString(), "%");
			} else {
				res = dbMeta.getColumns(null, null, datas.get("dbTableId")
						.toString(), "%");
			}
			// res = dbMeta.getColumns(null, null,
			// datas.get("dbTableId").toString(), "%");
			while (res.next()) {
				String columnName = res.getString("COLUMN_NAME");// 列名
				String dataTypeName = res.getString("TYPE_NAME");// 字段类型名称
				int columnSize = res.getInt("COLUMN_SIZE");// 列大小
				String remarks = res.getString("REMARKS");// 列描述

				if (remarks == null) {
					remarks = columnName;
				}
				Map<String, Object> resultMap = new HashMap<String, Object>();
				resultMap.put("source_field", columnName);
				resultMap.put("source_field_type", dataTypeName);
				resultMap.put("source_field_length", columnSize);
				resultMap.put("source_field_name", remarks);

				ResultList.add(resultMap);
			}
			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息或表名有误 ");
		} finally {
			returnConnection();
		}
		return ResultList;
	}

	@WebRemote
	public List<Map<String, Object>> getSourceFieldsCombo(
			HashMap<String, Object> datas) throws Exception {
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		List<Map<String, Object>> ResultList = new ArrayList<Map<String, Object>>();
		try {
			conn = getDBConnection(datas);
			DatabaseMetaData dbMeta = conn.getMetaData();
			ResultSet res;
			if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(datas
					.get("database_type"))) {
				res = dbMeta.getColumns(null, datas.get("db_username")
						.toString().toUpperCase(), datas.get("dbTableId")
						.toString(), "%");
			} else {
				res = dbMeta.getColumns(null, null, datas.get("dbTableId")
						.toString(), "%");
			}
			// res = dbMeta.getColumns(null, null,
			// datas.get("dbTableId").toString(), "%");
			while (res.next()) {
				String columnName = res.getString("COLUMN_NAME");// 列名
				Map<String, Object> resultMap = new HashMap<String, Object>();
				resultMap.put("code", columnName);
				resultMap.put("text", columnName);
				ResultList.add(resultMap);
			}
			if (ResultList != null && ResultList.size() > 0) {
				Collections.sort(ResultList, new Comparator<Map>() {

					@Override
					public int compare(Map m1, Map m2) {
						int ret = 0;
						ret = m1.get("code").toString()
								.compareTo(m2.get("code").toString());
						return ret;
					}

				});
			}

			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息或表名有误 ");
		} finally {
			returnConnection();
		}
		return ResultList;
	}

	/**
	 * 获得所选择源数据库的表信息,包含分页
	 * 
	 * @param formData
	 * @return
	 * @throws Exception
	 */
	@WebRemote
	public List<Map<String, Object>> getFieldsWithPage(
			HashMap<String, Object> formData, int type) throws Exception {
		String getListSql = "";
		// 查询条件
		String _BLURQUERY = "";
		if (null != formData.get("BLURQUERY")) {
			_BLURQUERY = formData.get("BLURQUERY").toString();
		}
		// 判断对象类型
		int objectType = 1;
		if (formData.get("objectType") != null
				&& !formData.get("objectType").equals("")) {
			objectType = Integer
					.parseInt(formData.get("objectType").toString());
		}
		List<Map<String, Object>> list = new ArrayList();
		try {
			conn = getDBConnection(formData);
			DatabaseMetaData meta = conn.getMetaData();
			String[] types = { "TABLE" };
			ResultSet rs = null;
			PreparedStatement pre = null;
			if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(formData
					.get("database_type"))) {
				if (1 == type) {
					if (objectType == 2) {// 视图
						getListSql = "SELECT * FROM (SELECT ROW_.*, ROWNUM ROWNUM_ FROM (select '1' as a,'2' as b,view_name from user_views ";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							// getListSql+=" where view_name like '%"+_BLURQUERY+"%' ";
							// 不区分大小写：
							getListSql += " where upper(view_name) like upper('%"
									+ _BLURQUERY + "%') ";
						}
						getListSql += " order by view_name) ROW_ WHERE ROWNUM <= "
								+ (Integer.parseInt(formData.get("limit")
										.toString()) + Integer
										.parseInt(formData.get("start")
												.toString()))
								+ ") WHERE ROWNUM_ > " + formData.get("start");
					} else {
						getListSql = "SELECT * FROM (SELECT ROW_.*, ROWNUM ROWNUM_ FROM (select '1' as a,'2' as b,table_name from user_tables ";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							// getListSql+=" where table_name like '%"+_BLURQUERY+"%' ";
							// 不区分大小写：
							getListSql += " where upper(table_name) like upper('%"
									+ _BLURQUERY + "%') ";
						}
						getListSql += " order by table_name) ROW_ WHERE ROWNUM <= "
								+ (Integer.parseInt(formData.get("limit")
										.toString()) + Integer
										.parseInt(formData.get("start")
												.toString()))
								+ ") WHERE ROWNUM_ > " + formData.get("start");
					}
				} else {
					if (objectType == 2) {// 视图
						getListSql = "select '1' as a,'2' as b,view_name from user_views ";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							// getListSql+=" where view_name like '%"+_BLURQUERY+"%' ";
							// 不区分大小写：
							getListSql += " where upper(view_name) like upper('%"
									+ _BLURQUERY + "%') ";
						}
						getListSql += " order by view_name ";
					} else {
						getListSql = "select '1' as a,'2' as b,table_name from user_tables ";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							// getListSql+=" where table_name like '%"+_BLURQUERY+"%' ";
							// 不区分大小写：
							getListSql += " where upper(table_name) like upper('%"
									+ _BLURQUERY + "%') ";
						}
						getListSql += " order by table_name ";
					}

				}
				System.out.println("getListSql=" + getListSql);
				try {
					pre = conn.prepareStatement(getListSql);
					rs = pre.executeQuery();
				} catch (Exception e) {
					e.printStackTrace();
					throw new Exception(e.getMessage());
				}
			} else if (CommonDBUtils.DATABASE_TYPE_POSTGRESQL.equals(formData
					.get("database_type"))) {
				String schema = "public";
				if (formData.get("connect_method") != null
						&& !formData.get("connect_method").toString()
								.equals("")) {
					schema = formData.get("connect_method").toString();
				}

				if (1 == type) {
					getListSql = "SELECT '1'as a,'2' as b,tablename FROM pg_tables where schemaname = '"
							+ schema + "' ";
					if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
						getListSql += " and tablename like '%" + _BLURQUERY
								+ "%' ";
					}
					getListSql += "ORDER   BY   tablename limit "
							+ formData.get("limit") + " offset "
							+ formData.get("start");
				} else {
					getListSql = "SELECT '1'as a,'2' as b,tablename FROM pg_tables where schemaname = '"
							+ schema + "' ";
					if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
						getListSql += " and tablename like '%" + _BLURQUERY
								+ "%' ";
					}
					getListSql += "ORDER   BY   tablename ";
				}
				System.out.println("getTableSql=" + getListSql);
				try {
					pre = conn.prepareStatement(getListSql);
					rs = pre.executeQuery();
				} catch (Exception e) {
					e.printStackTrace();
					throw new Exception(e.getMessage());
				}
			} else if (CommonDBUtils.DATABASE_TYPE_MYSQL.equals(formData
					.get("database_type"))) {// mysql
				if (1 == type) {
					if (objectType == 2) {// 视图
						getListSql = "select '1'as a,'2' as b,table_name from information_schema.views where table_schema='"
								+ formData.get("database_name").toString()
								+ "'";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							getListSql += " where table_name like '%"
									+ _BLURQUERY + "%' ";
						}
						getListSql += " order by table_name limit "
								+ formData.get("limit") + " offset "
								+ formData.get("start");
					} else {
						getListSql = "select '1'as a,'2' as b,table_name from information_schema.tables where table_schema='"
								+ formData.get("database_name").toString()
								+ "' and table_type = 'BASE TABLE' ";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							getListSql += " and table_name like '%"
									+ _BLURQUERY + "%' ";
						}
						getListSql += " order by table_name limit "
								+ formData.get("limit") + " offset "
								+ formData.get("start");
					}
				} else {
					if (objectType == 2) {// 视图
						getListSql = "select '1'as a,'2' as b,table_name from information_schema.views where table_schema='"
								+ formData.get("database_name").toString()
								+ "'";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							getListSql += " and table_name like '%"
									+ _BLURQUERY + "%' ";
						}
						getListSql += " order by table_name ";
					} else {
						getListSql = "select '1'as a,'2' as b,table_name from information_schema.tables where table_schema='"
								+ formData.get("database_name").toString()
								+ "' and table_type = 'BASE TABLE' ";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							getListSql += " and table_name like '%"
									+ _BLURQUERY + "%' ";
						}
						getListSql += " order by table_name ";
					}

				}
				System.out.println("getListSql=" + getListSql);
				try {
					pre = conn.prepareStatement(getListSql);
					rs = pre.executeQuery();
				} catch (Exception e) {
					e.printStackTrace();
					throw new Exception(e.getMessage());
				}
			} else if (CommonDBUtils.DATABASE_TYPE_KBDB.equals(formData
					.get("database_type"))) { // KBDB
				String schema = "public";
				if (1 == type) {
					if (objectType == 2) {// 视图
						getListSql = "select '1'as a,'2' as b,table_name from information_schema.views where table_catalog = '"
								+ formData.get("database_name").toString()
								+ "' and table_schema = '" + schema + "'";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							getListSql += " where table_name like '%"
									+ _BLURQUERY + "%' ";
						}
						getListSql += " order by table_name limit "
								+ formData.get("limit") + " offset "
								+ formData.get("start");
					} else {
						getListSql = "select '1'as a,'2' as b,table_name from information_schema.tables where table_catalog ='"
								+ formData.get("database_name").toString()
								+ "' and table_schema = '"
								+ schema
								+ "' and table_type = 'BASE TABLE' ";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							getListSql += " and table_name like '%"
									+ _BLURQUERY + "%' ";
						}
						getListSql += " order by table_name limit "
								+ formData.get("limit") + " offset "
								+ formData.get("start");
					}
				} else {
					if (objectType == 2) {// 视图
						getListSql = "select '1'as a,'2' as b,table_name from information_schema.views where table_catalog='"
								+ formData.get("database_name").toString()
								+ "' and table_schema = '" + schema + "'";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							getListSql += " and table_name like '%"
									+ _BLURQUERY + "%' ";
						}
						getListSql += " order by table_name ";
					} else {
						getListSql = "select '1'as a,'2' as b,table_name from information_schema.tables where table_catalog='"
								+ formData.get("database_name").toString()
								+ "' and table_schema = '"
								+ schema
								+ "' and table_type = 'BASE TABLE' ";
						if (_BLURQUERY != null && !_BLURQUERY.equals("")) {
							getListSql += " and table_name like '%"
									+ _BLURQUERY + "%' ";
						}
						getListSql += " order by table_name ";
					}

				}
				System.out.println("getListSql=" + getListSql);
				try {
					pre = conn.prepareStatement(getListSql);
					rs = pre.executeQuery();
				} catch (Exception e) {
					e.printStackTrace();
					throw new Exception(e.getMessage());
				}
			}

			while (rs.next()) {
				Map<String, Object> param = new HashMap<String, Object>();
				param.put("code", rs.getString(3));
				param.put("text", rs.getString(3));
				list.add(param);
			}
			if (list != null && list.size() > 0) {
				Collections.sort(list, new Comparator<Map>() {

					@Override
					public int compare(Map m1, Map m2) {
						int ret = 0;
						ret = m1.get("code").toString()
								.compareTo(m2.get("code").toString());
						return ret;
					}

				});
			}
			// System.out.println("list:" + list);
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			returnConnection();
		}
		return list;
	}

	public Connection getDBConnectionByConfig(HashMap dbData)
			throws InstantiationException, IllegalAccessException,
			ClassNotFoundException, SQLException {
		Class.forName(dbData.get("database_driver").toString());
		conn = DriverManager.getConnection(getUrl(dbData).toString(), dbData
				.get("db_username").toString(), dbData.get("db_password")
				.toString());
		if (conn == null) {
			System.out.println("获取连接为空:" + dbData.toString());
		}
		return conn;
	}

	/**
	 * 通过sql语句获取字段元数据
	 * 
	 * @param datas
	 * @return
	 * @throws Exception
	 */
	@WebRemote
	public List<Map<String, Object>> getDatasBySql(HashMap<String, Object> datas)
			throws Exception {
		// System.out.println("getDatas()=" + datas);
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		List<Map<String, Object>> ResultList = new ArrayList<Map<String, Object>>();
		try {
			conn = getDBConnection(datas);
			DatabaseMetaData dbMeta = conn.getMetaData();

			int m = 0;
			ResultSet res;
			String sql_test = "select sqltext.* from ( "
					+ datas.get("sql_text").toString() + " )sqltext where 1=0";
			// if("1".equals(datas.get("type"))){
			res = conn.prepareStatement(sql_test).executeQuery();

			ResultSetMetaData rsmd = res.getMetaData();
			// res = dbMeta.getColumns(null, null, "MES_PART_INFO_DISPATCH",
			// "%");

			for (int i = 1; i <= rsmd.getColumnCount(); i++) {

				String columnName = rsmd.getColumnName(i);// 列名
				String dataTypeName = rsmd.getColumnTypeName(i);
				int columnSize = rsmd.getColumnDisplaySize(i);
				String remarks = rsmd.getColumnLabel(i);
				String tableName = rsmd.getTableName(i);// 表名

				int columnPrecision = rsmd.getPrecision(i);
				int columnScale = rsmd.getScale(i);// 列精度(小数点)
				// String columnName = res.getString("COLUMN_NAME");// 列名
				// String dataTypeName = res.getString("TYPE_NAME");// 字段类型名称
				// int columnSize = res.getInt("COLUMN_SIZE");// 列大小
				// String remarks = res.getString("REMARKS");// 列描述

				// 对描述需要进行处理。过滤掉特殊字符

				if (remarks == null) {
					remarks = columnName;
				} else {
					String regEx = "[`~!@#$%^&*()+=|{}':;'\\[\\].<>/?~！@#￥%……&*（）——+|{}【】‘；：”“’。，、？]";
					Pattern p = Pattern.compile(regEx);
					remarks = p.matcher(remarks).replaceAll("").trim();
				}
				Map<String, Object> resultMap = new HashMap<String, Object>();
				resultMap.put("tablename_en", tableName);
				resultMap.put("name_item", columnName);
				resultMap.put("datatype", dataTypeName);
				resultMap.put("length", columnSize);
				resultMap.put("columnScale", columnScale);
				resultMap.put("columnPrecision", columnPrecision);
				resultMap.put("remarks", remarks);

				ResultList.add(m, resultMap);
				m++;
			}

			// System.out.println(ResultList);
			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息或表名有误 ");
		} finally {
			returnConnection();
		}
		// 将结果和返回信息存放在一个list中
		Map<String, Object> resultAllMap = new HashMap<String, Object>();
		List<Map<String, Object>> resultAllList = new ArrayList<Map<String, Object>>();

		resultAllMap.put("retInfo", retMap);
		resultAllMap.put("resultInfo", ResultList);
		resultAllList.add(0, resultAllMap);
		// System.out.println(resultAllList);

		return resultAllList;
	}

	/**
	 * 根据sql语句获取源字段信息
	 * 
	 * @param datas
	 * @return
	 * @throws Exception
	 */
	@WebRemote
	public List<Map<String, Object>> getSourceFieldsComboBySql(
			HashMap<String, Object> datas) throws Exception {
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		List<Map<String, Object>> ResultList = new ArrayList<Map<String, Object>>();
		try {
			conn = getDBConnection(datas);
			DatabaseMetaData dbMeta = conn.getMetaData();
			ResultSet res;
			String sql_test = "select sqltext.* from ( "
					+ datas.get("sql_text").toString() + " )sqltext where 1=0";

			res = conn.prepareStatement(sql_test).executeQuery();

			ResultSetMetaData rsmd = res.getMetaData();

			for (int i = 1; i <= rsmd.getColumnCount(); i++) {

				String columnName = rsmd.getColumnName(i);// 列名

				Map<String, Object> resultMap = new HashMap<String, Object>();
				resultMap.put("code", columnName);
				resultMap.put("text", columnName);
				ResultList.add(resultMap);

			}
			if (ResultList != null && ResultList.size() > 0) {
				Collections.sort(ResultList, new Comparator<Map>() {

					@Override
					public int compare(Map m1, Map m2) {
						int ret = 0;
						ret = m1.get("code").toString()
								.compareTo(m2.get("code").toString());
						return ret;
					}

				});
			}

			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息有误 ");
		} finally {
			returnConnection();
		}
		return ResultList;
	}

	@WebRemote
	public List<Map<String, Object>> getDatasComboBySql(
			HashMap<String, Object> datas) throws Exception {
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		List<Map<String, Object>> ResultList = new ArrayList<Map<String, Object>>();
		try {
			conn = getDBConnection(datas);

			ResultSet res;

			String sql_test = "select sqltext.* from ( "
					+ datas.get("sql_text").toString() + " )sqltext where 1=0";

			res = conn.prepareStatement(sql_test).executeQuery();

			ResultSetMetaData rsmd = res.getMetaData();

			for (int i = 1; i <= rsmd.getColumnCount(); i++) {

				String columnName = rsmd.getColumnName(i);// 列名
				String dataTypeName = rsmd.getColumnTypeName(i);
				int columnSize = rsmd.getColumnDisplaySize(i);
				String remarks = rsmd.getColumnLabel(i);

				if (remarks == null) {
					remarks = columnName;
				}
				Map<String, Object> resultMap = new HashMap<String, Object>();

				// 过滤掉非时间类型字段
				if (dataTypeName.toUpperCase().equals("DATE")
						|| dataTypeName.toUpperCase().equals("DATETIME")
						|| dataTypeName.toUpperCase().equals("TIMESTAMP")) {
					resultMap.put("code", columnName);
					resultMap.put("text", columnName + "[" + remarks + "]["
							+ dataTypeName + "(" + columnSize + ")]");

					ResultList.add(resultMap);
				}

			}

			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息或表名有误 ");
		} finally {
			returnConnection();
		}

		return ResultList;
	}

	/**
	 * 获得指定的表的字段信息(返回map）
	 * 
	 * @param datas
	 * @return
	 * @throws Exception
	 */

	@WebRemote
	public Map<String, Object> getDatasInMap(HashMap<String, Object> datas)
			throws Exception {
		// System.out.println("getDatas()=" + datas);
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		HashMap<String, Object> retFieldMap = new HashMap<String, Object>();
		try {
			conn = getDBConnection(datas);
			DatabaseMetaData dbMeta = conn.getMetaData();

			// 得到数据表的主键 （ID）
			ResultSet pkRSet;
			// if("1".equals(datas.get("type"))){
			if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(datas
					.get("database_type"))) {
				String getPrimarySql = "select cu.* from user_cons_columns cu, user_constraints au where cu.constraint_name = au.constraint_name "
						+ "and au.constraint_type = 'P' and au.table_name = '"
						+ datas.get("dbTableId") + "'";
				pkRSet = conn.prepareStatement(getPrimarySql).executeQuery();
			} else {
				pkRSet = dbMeta.getPrimaryKeys(null, null,
						datas.get("dbTableId").toString());
			}
			List<Map<String, Object>> pkResult = new ArrayList<Map<String, Object>>();

			int i = 0;
			while (pkRSet.next()) {
				Map<String, Object> param = new HashMap<String, Object>();

				param.put("pk", pkRSet.getObject(4).toString());
				pkResult.add(i, param);
				i++;
			}
			// System.out.println("===============================" + pkResult);
			ResultSet res = null;
			;
			// if("1".equals(datas.get("type"))){
			if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(datas
					.get("database_type"))) {
				String getColumnSql = "select t.*,t.data_type as TYPE_NAME,t.data_length as COLUMN_SIZE,c.COMMENTS as REMARKS "
						+ "from user_tab_columns t,user_col_comments c where t.table_name = c.table_name "
						+ "and t.column_name = c.column_name and t.table_name = '"
						+ datas.get("dbTableId") + "'";
				res = conn.prepareStatement(getColumnSql).executeQuery();
			} else if (CommonDBUtils.DATABASE_TYPE_MYSQL.equals(datas
					.get("database_type"))) {// MYSQL
				// ---------------此处因为数据字典与表本身的定义不一致，故采用sql语句拆分的方法
				String getColumnSql = " select "
						+ " a.TABLE_NAME,  "
						+ " a.COLUMN_NAME, "
						+ " a.data_type as TYPE_NAME, "
						+ " (case when a.leftk = 0 then null else (case when a.douhao = 0 then substr(a.column_type,a.leftk+1,a.rightk-a.leftk-1) else substr(a.column_type,a.leftk+1,a.douhao-a.leftk-1) end)end) as COLUMN_SIZE, "
						+ " (case when a.leftk = 0 then null else (case when a.douhao = 0 then substr(a.column_type,a.leftk+1,a.rightk-a.leftk-1) else substr(a.column_type,a.leftk+1,a.douhao-a.leftk-1) end)end) as DATA_PRECISION, "
						+ " (case when a.leftk = 0 then null else (case when a.douhao = 0 then null else substr(a.column_type,douhao+1,a.rightk-a.douhao-1) end)end)  as DATA_SCALE, "
						+ " a.column_comment as REMARKS " + " from (SELECT "
						+ " 	isc.*, "
						+ " 	instr(isc.column_type, '(') AS leftk, "
						+ " 	instr(isc.column_type, ')') AS rightk, "
						+ " 	instr(isc.column_type, ',') AS douhao " + " FROM "
						+ " 	information_schema.COLUMNS isc " + " WHERE "
						+ " 	isc.table_schema = '"
						+ datas.get("database_name").toString().toLowerCase()
						+ "' " + " AND isc.table_name = '"
						+ datas.get("dbTableId").toString().toLowerCase()
						+ "')a ";

				res = conn.prepareStatement(getColumnSql).executeQuery();
			}

			while (res.next()) {
				String tableName = res.getString("TABLE_NAME");// 表名
				String columnName = res.getString("COLUMN_NAME");// 列名
				String dataTypeName = res.getString("TYPE_NAME");// 字段类型名称
				int columnSize = res.getInt("COLUMN_SIZE");// 列大小
				int columnPrecision = res.getInt("DATA_PRECISION");
				int columnScale = res.getInt("DATA_SCALE");// 列精度(小数点)
				String remarks = res.getString("REMARKS");// 列描述

				// 对描述需要进行处理。过滤掉特殊字符

				if (remarks == null) {
					remarks = columnName;
				} else {
					String regEx = "[`~!@#$%^&*()+=|{}':;'\\[\\].<>/?~！@#￥%……&*（）——+|{}【】‘；：”“’。，、？]";
					Pattern p = Pattern.compile(regEx);
					remarks = p.matcher(remarks).replaceAll("").trim();
				}
				String ispk = "00";// 是否是主键
				for (int j = 0; j < pkResult.size(); j++) {
					Map<String, Object> param = new HashMap<String, Object>();
					param = pkResult.get(j);
					if (columnName.equals(param.get("pk").toString())) {
						ispk = "01";
					}
				}
				Map<String, Object> resultMap = new HashMap<String, Object>();
				resultMap.put("tablename_en", tableName);
				resultMap.put("name_item", columnName);
				resultMap.put("ispk", ispk);
				resultMap.put("datatype", dataTypeName);
				resultMap.put("length", columnSize);
				resultMap.put("columnScale", columnScale);
				resultMap.put("columnPrecision", columnPrecision);
				resultMap.put("remarks", remarks);

				retFieldMap.put(columnName, resultMap);
			}

			// System.out.println(ResultList);
			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
			if (retFieldMap.size() == 0) {
				retMap.put("retcode", 0);
				retMap.put("retmsg", "获取字段信息失败！请检查连接信息及相关表名！");
			}
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息或表名有误 ");
		} finally {
			returnConnection();
		}
		retMap.put("retdata", retFieldMap);

		return retMap;
	}

	/**
	 * 获得指定的表的字段信息(返回map）
	 * 
	 * @param datas
	 * @return
	 * @throws Exception
	 */

	@WebRemote
	public Map<String, Object> getDatasInMapWithConn(
			HashMap<String, Object> datas, Connection con) throws Exception {
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		HashMap<String, Object> retFieldMap = new HashMap<String, Object>();
		ResultSet res = null;
		PreparedStatement ps = null;
		try {

			// if("1".equals(datas.get("type"))){
			if (CommonDBUtils.DATABASE_TYPE_ORACLE.equals(datas
					.get("database_type"))) {
				String getColumnSql = "select t.*,t.data_type as TYPE_NAME,t.data_length as COLUMN_SIZE,c.COMMENTS as REMARKS "
						+ "from user_tab_columns t,user_col_comments c where t.table_name = c.table_name "
						+ "and t.column_name = c.column_name and t.table_name = '"
						+ datas.get("dbTableId") + "'";
				ps = con.prepareStatement(getColumnSql);
				res = ps.executeQuery();
			} else if (CommonDBUtils.DATABASE_TYPE_MYSQL.equals(datas
					.get("database_type"))) {// MYSQL
				// ---------------此处因为数据字典与表本身的定义不一致，故采用sql语句拆分的方法
				String getColumnSql = " select "
						+ " a.TABLE_NAME,  "
						+ " a.COLUMN_NAME, "
						+ " a.data_type as TYPE_NAME, "
						+ " (case when a.leftk = 0 then null else (case when a.douhao = 0 then substr(a.column_type,a.leftk+1,a.rightk-a.leftk-1) else substr(a.column_type,a.leftk+1,a.douhao-a.leftk-1) end)end) as COLUMN_SIZE, "
						+ " (case when a.leftk = 0 then null else (case when a.douhao = 0 then substr(a.column_type,a.leftk+1,a.rightk-a.leftk-1) else substr(a.column_type,a.leftk+1,a.douhao-a.leftk-1) end)end) as DATA_PRECISION, "
						+ " (case when a.leftk = 0 then null else (case when a.douhao = 0 then null else substr(a.column_type,douhao+1,a.rightk-a.douhao-1) end)end)  as DATA_SCALE, "
						+ " a.column_comment as REMARKS " + " from (SELECT "
						+ " 	isc.*, "
						+ " 	instr(isc.column_type, '(') AS leftk, "
						+ " 	instr(isc.column_type, ')') AS rightk, "
						+ " 	instr(isc.column_type, ',') AS douhao " + " FROM "
						+ " 	information_schema.COLUMNS isc " + " WHERE "
						+ " 	isc.table_schema = '"
						+ datas.get("database_name").toString().toLowerCase()
						+ "' " + " AND isc.table_name = '"
						+ datas.get("dbTableId").toString().toLowerCase()
						+ "')a ";

				ps = con.prepareStatement(getColumnSql);
				res = ps.executeQuery();
			}

			while (res.next()) {
				String tableName = res.getString("TABLE_NAME");// 表名
				String columnName = res.getString("COLUMN_NAME");// 列名
				String dataTypeName = res.getString("TYPE_NAME");// 字段类型名称
				int columnSize = res.getInt("COLUMN_SIZE");// 列大小
				int columnPrecision = res.getInt("DATA_PRECISION");
				int columnScale = res.getInt("DATA_SCALE");// 列精度(小数点)
				String remarks = res.getString("REMARKS");// 列描述

				// 对描述需要进行处理。过滤掉特殊字符

				if (remarks == null) {
					remarks = columnName;
				} else {
					String regEx = "[`~!@#$%^&*()+=|{}':;'\\[\\].<>/?~！@#￥%……&*（）——+|{}【】‘；：”“’。，、？]";
					Pattern p = Pattern.compile(regEx);
					remarks = p.matcher(remarks).replaceAll("").trim();
				}
				String ispk = "00";// 是否是主键

				Map<String, Object> resultMap = new HashMap<String, Object>();
				resultMap.put("tablename_en", tableName);
				resultMap.put("name_item", columnName);
				resultMap.put("ispk", ispk);
				resultMap.put("datatype", dataTypeName);
				resultMap.put("length", columnSize);
				resultMap.put("columnScale", columnScale);
				resultMap.put("columnPrecision", columnPrecision);
				resultMap.put("remarks", remarks);

				retFieldMap.put(columnName, resultMap);
			}
			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
			if (retFieldMap.size() == 0) {
				retMap.put("retcode", 0);
				retMap.put("retmsg", "获取字段信息失败！请检查连接信息及相关表名！");
			}
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息或表名有误 ");
		} finally {
			res.close();
			ps.close();
		}
		retMap.put("retdata", retFieldMap);

		return retMap;
	}
}
