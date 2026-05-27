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
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.system.config.Configs;

/**
 * 清空表数据构件
 * 
 *
 */
public class DITableCleanComponent implements Component {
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
		Map<String, ArrayList<HashMap<String, String>>> sharesField = new HashMap<>();
		try {
			Class.forName(driver);
			conn = DriverManager.getConnection(url, username, password);
			conn.setAutoCommit(false);
			ps = conn.prepareStatement("truncate table "+tableName);
			ps.executeUpdate();
			
			conn.commit();
			Map<Object, Object> retMap = new HashMap();
			retMap.put("data", data);
			result.setStatus(Boolean.valueOf(true));
			// 存放执行结果传递给下一个节点构件
			result.getValues().putAll(retMap);
			//return result;
		} catch (Exception e) {
			try {
				conn.rollback();
			} catch (SQLException e1) {
				// TODO 自动生成的 catch 块
				e1.printStackTrace();
			} 
			
			e.printStackTrace();
			throw new RuntimeException("数据表清空异常！",e);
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
		return result;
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
					ps.setInt(i, Integer.parseInt(value));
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
		StringBuffer sqlb = new StringBuffer("insert into " + tableName + "(");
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
		return sqlb.append(")").toString();
	}
}