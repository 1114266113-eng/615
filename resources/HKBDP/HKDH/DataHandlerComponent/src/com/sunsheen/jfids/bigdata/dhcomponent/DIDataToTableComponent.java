package com.sunsheen.jfids.bigdata.dhcomponent;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;




import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedDataEffect;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.system.config.Configs;

/**
 * 共享库-数据库存储构件
 * 
 *
 */
public class DIDataToTableComponent implements Component {
	private static final int MAX_CACHE_COUNT = 10240;
	private List<String> tableColumns = new ArrayList<String>();

	@Override
	public Result run(Execution execution) {
		Result result = new Result();
		// 获取上一节点结果
		FormattedData data = (FormattedData) execution.getResult().getValues()
				.get("data");
		// 获取当前构件参数列表
		List<Map<String, Object>> params = execution.getJob().getModel()
				.getConfig().getParams();
		String tableName = "";
		for (Map<String, Object> map : params) {
			if ("tableName".equals(map.get("name"))) {
				tableName = (String) map.get("value");
			}
		}

		//-----------------------------
		//获取连接信息
		String driver = Configs.get("DataInConfigs.didriver");
		String url = Configs.get("DataInConfigs.diurl");
		String username = Configs.get("DataInConfigs.diusername");
		String password = Configs.get("DataInConfigs.dipassword");
		Connection conn = null;
		PreparedStatement ps = null;
		ResultSet resultSet = null;
		ResultSetMetaData metaData = null;
		int count = 0;
		List<Map<String, Object>> services = null;
		Map<String, ArrayList<HashMap<String, String>>> sharesField = new HashMap<>();// 保存所有共享字段
		try {
			Class.forName(driver);
			conn = DriverManager.getConnection(url, username, password);
			conn.setAutoCommit(false);
			//--------------------------------------------------
			//conn = sessionDW.getSession().disconnect();
			int cacheCount = 0;
			int index = 0;
			Map<String, Object> dataAll = new HashMap<>();
			FormattedDataEffect fde = new FormattedDataEffect();
			while ((data != null)) {
				if (data.size() <= index) {
					break;
				}
				Map<String, FormattedEntity> rowData = data.get(index);
				Map<Integer, String> fieldLocation = new HashMap<>();// 保存位置的字段名
				if (ps == null) {
					ps = conn.prepareStatement(generateInsertSQL(tableName,
							rowData, fieldLocation));// 生成sql
				}

				try {
					setPreparedStatementValue(ps,
							rowData, tableColumns, sharesField, fieldLocation,
							services);
					if (++cacheCount > MAX_CACHE_COUNT) {
						cacheCount = 0;
						ps.executeBatch();
						conn.commit();
					}
				} catch (Exception e) {
					e.printStackTrace();
					throw new RuntimeException("数据写入表异常！",e);
				}
				count++;
				index++;
			}

			/**
			 * 统计记录
			 */
			fde.outputRow = index;
			fde.inputRow = index;
			fde.effectRow = 0;
			if (cacheCount > 0) {
				if (ps != null) {
					ps.executeBatch();
				}
				conn.commit();
			}
			Map<Object, Object> retMap = new HashMap();
			result.setStatus(Boolean.valueOf(true));
			// 存放执行结果传递给下一个节点构件
			result.getValues().putAll(retMap);
			return result;
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException("数据写入表异常！",e);
		} finally {
			try {
				if (ps != null) {
					ps.close();
				}
				if (conn != null)
					conn.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
		//return result;
	}

	/**
	 * 添加数据
	 * 
	 * @param ps
	 * @param mapData
	 * @param columns
	 * @param sharesField
	 *            所有服务的共享字段
	 * @param fieldLocation
	 *            字段位置
	 * @param services
	 *            fu'wu
	 * @throws SQLException
	 */
	public void setPreparedStatementValue(PreparedStatement ps,
			Map<String, FormattedEntity> mapData, List<String> columns,
			Map<String, ArrayList<HashMap<String, String>>> sharesField,
			Map<Integer, String> fieldLocation,
			List<Map<String, Object>> services) throws SQLException {

		// 保存字段名字和字段类型
		ArrayList<HashMap<String, Object>> fieldNameTypeList = new ArrayList<>();
		Map<String, Object> colDate = new HashMap<>();// 保存数据
		for (int i = 1; i <= columns.size(); i++) {
			String name = columns.get(i - 1);
			String value = mapData.get(name).getValue();
			String type = mapData.get(name).getType();

			if (value != null) {
				if ("double".equals(type)) {
					ps.setDouble(i, Double.parseDouble(value));
					colDate.put(fieldLocation.get(i), Double.parseDouble(value));

				} else if ("float".equals(type)) {
					//ps.setInt(i, Integer.parseInt(value));
					ps.setFloat(i, Float.parseFloat(value));
					colDate.put(fieldLocation.get(i), Float.parseFloat(value));

				} else if ("int".equals(type)) {
					ps.setInt(i, Integer.parseInt(value));
					colDate.put(fieldLocation.get(i), Integer.parseInt(value));

				} else if ("byte".equals(type)) {
					ps.setBytes(i, new String(value).getBytes());
					colDate.put(fieldLocation.get(i),
							new String(value).getBytes());

				} else if ("date".equals(type)) {
					ps.setDate(i, java.sql.Date.valueOf(value));
					colDate.put(fieldLocation.get(i),
							java.sql.Date.valueOf(value));

				} else if ("time".equals(type)) {
					ps.setTime(i, new Time(Long.parseLong(value)));
					colDate.put(fieldLocation.get(i),
							new Time(Long.parseLong(value)));

				} else if ("timestamp".equals(type)) {
					ps.setTimestamp(i, Timestamp.valueOf(value));
					colDate.put(fieldLocation.get(i), Timestamp.valueOf(value));

				} else {
					ps.setString(i, value);
					colDate.put(fieldLocation.get(i),
							new String(value).getBytes());

				}
			} else {
				ps.setObject(i, null);
			}
		}
		ps.addBatch();
	}

	/**
	 * 生成sql
	 * 
	 * @param tableName
	 * @param fmd
	 * @return
	 */
	private String generateInsertSQL(String tableName,
			Map<String, FormattedEntity> rowData,
			Map<Integer, String> fieldLocation) {
		StringBuffer sqlb = new StringBuffer("insert into dw." + tableName + "(");
		boolean flag = true;
		int num = 1;
		for (String column : rowData.keySet()) {
			tableColumns.add(column);
			if (flag) {
				sqlb.append(column);
				fieldLocation.put(num++, column);// 添加字段位置
				flag = false;
			} else {
				sqlb.append("," + column);
				fieldLocation.put(num++, column);// 添加字段位置
			}
		}
		sqlb.append(")values(");
		flag = true;
		for (int i = 0; i < rowData.size(); i++) {
			if (flag) {
				sqlb.append("?");
				flag = false;
			} else {
				sqlb.append(",?");
			}
		}
		System.out.println("--------------------tsql="+sqlb+")");
		return sqlb.append(")").toString();
	}
}