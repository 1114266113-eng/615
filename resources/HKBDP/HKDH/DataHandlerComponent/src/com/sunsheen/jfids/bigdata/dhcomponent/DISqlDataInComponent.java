package com.sunsheen.jfids.bigdata.dhcomponent;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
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
 * 批次数据接入处理构件
 * 
 * @author wb，BingYu
 *
 *
 * change :
 * 		2018-12-28 :BingYu c_1 : 添加 BINARY类型的数据处理方式，用Object保存其byte值而不是用String
 */
public class DISqlDataInComponent implements Component {

	@Override
	public Result run(Execution execution) {
		String taskID = execution.getProcessDefinition().getId();
		String stepName = execution.getJob().getJobName();
		System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-开始执行");
		Result result = new Result();
		// 获取当前构件参数列表
		List<Map<String, Object>> params = execution.getJob().getModel()
				.getConfig().getParams();
		String sqlText = "";

		for (Map<String, Object> map : params) {
			if ("sqltext".equals(map.get("name"))) {
				sqlText = (String) map.get("value");
			}
		}
		String driver = Configs.get("DataInConfigs.didriver");
		String url = Configs.get("DataInConfigs.diurl");
		String username = Configs.get("DataInConfigs.diusername");
		String password = Configs.get("DataInConfigs.dipassword");
		// 连续数据库
		Connection connection = null;
		PreparedStatement prep = null;
		ResultSet resultSet = null;
		ResultSetMetaData metaData = null;

		FormattedData data = new FormattedData();
		// Map<String,Object> data = new HashMap<String,Object>();

		FormattedDataEffect fde = new FormattedDataEffect();
		// 转换后数据
		try {
			// 加载驱动程序
			Class.forName(driver);
			connection = DriverManager.getConnection(url, username, password);
			

			

			prep = connection.prepareStatement(sqlText);
			// prep.setString(1, batchNumber);
			// 获取结果
			resultSet = prep.executeQuery();
			// 获取各个列的信息
			metaData = resultSet.getMetaData();
			//-------add 18-05-23 修改状态
			while (resultSet.next()) {
				Map<String, FormattedEntity> map = new HashMap<String, FormattedEntity>();
				for (int i = 1; i <= metaData.getColumnCount(); i++) {
					// 列名
					int typeCode = (int) metaData.getColumnType(i);
					String col = metaData.getColumnName(i);
					
					String x = resultSet.getString(col);
					
					
					//String columnTypeName = metaData.getColumnTypeName(i);
					FormattedEntity fe = new FormattedEntity(null, x);
					
//					if("varchar".equals(columnTypeName)){
//						fe.setType("varchar");
//					}
//					if("timestamp".equals(columnTypeName)){
//						fe.setType("timestamp");
//					}
//					if("date".equals(columnTypeName)){
//						fe.setType("date");
//					}
//					if("int4".equals(columnTypeName)){
//						fe.setType("int");
//					}
					System.out.println(typeCode);
					if (java.sql.Types.TIMESTAMP == typeCode)
						fe.setType("timestamp");
					if (java.sql.Types.DATE == typeCode)
						fe.setType("date");
					if (java.sql.Types.INTEGER == typeCode||java.sql.Types.BIGINT == typeCode)
						fe.setType("int");
					if (java.sql.Types.FLOAT == typeCode||java.sql.Types.NUMERIC ==typeCode)
						fe.setType("float");
					if (java.sql.Types.DOUBLE == typeCode)
						fe.setType("double");
					if (java.sql.Types.VARCHAR == typeCode||java.sql.Types.CHAR == typeCode)
						fe.setType("varchar");
					//--------------c_1 :添加BINARY类型，处理byte
					
					if (java.sql.Types.BINARY == typeCode){
						fe.setType("byte");
						fe.setObjectValue(resultSet.getBytes(col));
					}
					
					//--------------c_1
					map.put(col, fe);
					x = null;
					col = null;
				}
				
				
				data.add(map);
				map = null;
			}
			
			prep.close();
			resultSet.close();
			

			/**
			 * 统计记录
			 */
			// getComponentContext(params).put("operation_type", "insert");
			// getComponentContext(params).put("operation_data_type", "share");
			// getComponentContext(params).put("operation_time", new
			// SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
			// getComponentContext(params).put("operation_num",
			// totalCount.longValue());
			// getComponentContext(params).put("opeartion_data_name",
			// tableName);
			// getComponentContext(params).put("batchId", batchNumber);
			//fde.inputRow = totalCount.intValue();
			//fde.outputRow = totalCount.intValue();
			fde.outputRow = data.size();
			fde.inputRow = data.size();
			fde.effectRow = 0;
			// 执行结果存放
			Map<Object, Object> retMap = new HashMap();
			retMap.put("retmsg", "已经将执行结果保存！");
			retMap.put("data", data);
			retMap.put("in", params);
			result.setStatus(Boolean.valueOf(true));
			// 存放执行结果传递给下一个节点构件
			result.getValues().putAll(retMap);
			System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-将执行结果传递给下一个节点构件");
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException("数据查询异常！",e);
		} finally {
			try {
				if (resultSet != null) {
					resultSet.close();
				}
				if (prep != null) {
					prep.close();
				}
				if (connection != null) {
					connection.close();
				}
			} catch (Exception e2) {
				e2.printStackTrace();
			}finally{
				System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-执行完毕！(I="+fde.inputRow+",O="+fde.outputRow+",E="+fde.effectRow+")");
			}

		}
		return result;

		/*
		 * // 获取当前构件配置参数 Map<String, Object> param =
		 * execution.getJob().getModel().getParams();
		 * System.out.println("---------------------------------------------");
		 * System.out.println(execution.getJob().getModel().getParams());
		 * 
		 * // 获取上一节点执行结果 Object str =
		 * execution.getResult().getValues().get("retmsg"); // 获取上个节点运行结果
		 * System.out.println(execution.getResult().getValues().get("retmsg"));
		 * try { Thread.sleep(100000); } catch (InterruptedException e) { //
		 * TODO 自动生成的 catch 块 e.printStackTrace(); } // 执行结果存放 Map<Object,
		 * Object> retMap = new HashMap<Object, Object>(); retMap.put("retmsg",
		 * "已经将执行结果保存！"); // retMap.put("data", params.ge) Result result = new
		 * Result(); result.setStatus(Boolean.valueOf(true)); //
		 * 存放执行结果传递给下一个节点构件 result.getValues().putAll(retMap); return result;
		 */
	}

	/**
	 * 写入行数据
	 * 
	 * @param data
	 *            同步数据存储集合
	 * @param map
	 *            行数据
	 * @param params
	 *            构件参数
	 */
	/*
	 * protected void writeData(FormattedData data, Map<String, FormattedEntity>
	 * map, Map<Object, Object> params) { if (isAsyncProcess(params)) {
	 * DataCache cache = (DataCache) params.get(ComponentParams.NEXT_PIPELINE);
	 * FormattedData rowData = new FormattedData(); rowData.add(map);
	 * cache.writeData(rowData); } else { data.add(map); } }
	 */
}