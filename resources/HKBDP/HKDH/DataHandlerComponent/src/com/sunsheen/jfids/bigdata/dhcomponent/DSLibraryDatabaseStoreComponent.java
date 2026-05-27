package com.sunsheen.jfids.bigdata.dhcomponent;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;




import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedDataEffect;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.system.config.Configs;

/**
 * 表输出(DW)
 * @author BingYu
 *
 *
 *  change :
 * 		2018-12-28 :BingYu c_1 : 若是bytea类型的，则取对象中的Object类型的数据而不是String类型的数据
 */
public class DSLibraryDatabaseStoreComponent implements Component {
	private static final int MAX_CACHE_COUNT = 10240;
	private List<String> tableColumns = new ArrayList<String>();

	@Override
	public Result run(Execution execution) {
		String stepName = execution.getJob().getJobName();
		String taskID = execution.getProcessDefinition().getId();
		System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-开始执行");
		Result result = new Result();
		// 获取上一节点结果
		FormattedData data = (FormattedData) execution.getResult().getValues()
				.get("data");
		if(data==null){
			System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-获取上一节点数据量：0");
		}else{
			System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-获取上一节点数据量："+data.size());
		}
		
		// 获取当前构件参数列表
		List<Map<String, Object>> params = execution.getJob().getModel()
				.getConfig().getParams();
		String tableName = "";
		String inputType = "";
		for (Map<String, Object> map : params) {
			if ("tableName".equals(map.get("name"))) {
				tableName = (String) map.get("value");
			}else if("inputType".equals(map.get("name"))){
				inputType = (String) map.get("value");
			}
		}

		//-----------------------------
		//获取连接信息
		String driver = Configs.get("DataHandlerConfig.driver");
		String url = Configs.get("DataHandlerConfig.url");
		String username = Configs.get("DataHandlerConfig.db_username");
		String password = Configs.get("DataHandlerConfig.db_password");
		String schema = Configs.get("DataHandlerConfig.schema");
		Connection conn = null;
		PreparedStatement ps = null;
		int count = 0;
		List<Map<String, Object>> services = null;
		// ArrayList fieldsTypes=null;
		Map<String, ArrayList<HashMap<String, String>>> sharesField = new HashMap<>();// 保存所有共享字段
		//DBSession sessionDW = DataBaseUtil.getHibernateSession("DW");
		FormattedDataEffect fde = new FormattedDataEffect();
		try {
			Class.forName(driver);
			conn = DriverManager.getConnection(url, username, password);
			conn.setAutoCommit(false);
			//若是覆盖，先清空表
			if(inputType!=null&&!inputType.equals("")&&inputType.equals("0")){
				System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-开始清空目标表-"+schema+"."+tableName);
				ps = conn.prepareStatement("truncate table "+schema+"."+tableName);
				ps.executeUpdate();
				ps.close();
				ps = null;
				System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-清空目标表完成-"+schema+"."+tableName);
			}
			//--------------------------------------------------
			int cacheCount = 0;
			int index = 0;
			
			while ((data != null)) {
				if (data.size() <= index) {
					break;
				}
				Map<String, FormattedEntity> rowData = data.get(index);
				Map<Integer, String> fieldLocation = new HashMap<>();// 保存位置的字段名
				if (ps == null) {
					ps = conn.prepareStatement(generateInsertSQL(schema+"."+tableName,
							rowData, fieldLocation));// 生成sql
				}

				try {
					setPreparedStatementValue(ps,
							rowData, tableColumns, sharesField, fieldLocation,
							services);// 所有共享服务的一行数据
					if (++cacheCount > MAX_CACHE_COUNT) {
						cacheCount = 0;
						ps.executeBatch();
						conn.commit();
						System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-"+index);
					}
				} catch (Exception e) {
					e.printStackTrace();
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
		} catch (Exception e) {
			//e.printStackTrace();
			result.setStatus(Boolean.valueOf(false));
			throw new RuntimeException("数据插入异常！",e);
		} finally {
			try {
				if (ps != null) {
					ps.close();
				}
				if (conn != null)
					conn.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}finally{
				System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-执行完毕！(I="+fde.inputRow+",O="+fde.outputRow+",E="+fde.effectRow+")");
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
		Map<String, Object> colDate = new HashMap<>();// 保存数据
		String uuids = UUID.randomUUID().toString().replaceAll("-", "").substring(0,32);
		ps.setString(1, uuids);
		colDate.put(fieldLocation.get(1),
				new String(uuids).getBytes());
		for (int i = 2; i <= columns.size()+1; i++) {
			String name = columns.get(i - 2);
			String value = mapData.get(name).getValue();
			String type = mapData.get(name).getType();

			if (value != null) {
				if ("double".equals(type)) {
					ps.setDouble(i, Double.parseDouble(value));
					colDate.put(fieldLocation.get(i), Double.parseDouble(value));

				} else if ("float".equals(type)) {
					ps.setFloat(i, Float.parseFloat(value));
					//ps.setInt(i, Integer.parseInt(value));
					colDate.put(fieldLocation.get(i), Float.parseFloat(value));

				} else if ("int".equals(type)) {
					ps.setInt(i, Integer.parseInt(value));
					colDate.put(fieldLocation.get(i), Integer.parseInt(value));

				} else if ("byte".equals(type)) {
					//--------------c_1  对于特殊类型需要特殊处理
					/*
					ps.setBytes(i, new String(value).getBytes());
					colDate.put(fieldLocation.get(i),
							new String(value).getBytes());
					
					
					*/
					ps.setBytes(i, (byte[])mapData.get(name).getObjectValue());
					
					colDate.put(fieldLocation.get(i),
							(byte[])mapData.get(name).getObjectValue());
					
					//--------------c_1  对于特殊类型需要特殊处理		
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
		String tableId = tableName+"tab_id";
		if(tableName.indexOf(".")>-1){
			tableId = tableId.split("\\.")[1];
		}
		StringBuffer sqlb = new StringBuffer("insert into " + tableName + "("+tableId+",");
		boolean flag = true;
		int num = 2;
		fieldLocation.put(1, tableId);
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
		sqlb.append(")values(?,");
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