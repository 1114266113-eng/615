package com.sunsheen.jfids.bigdata.dhcomponent;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;






import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedDataEffect;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

/**
 * 批次数据接入处理构件
 * 
 * @author wb
 *
 */
public class DILibraryInComponent implements Component {
	private static int limit = 10240;

	@Override
	public Result run(Execution execution) {
		Result result = new Result();
		DBSession session = DataBaseUtil.getHibernateSession();
		// 获取当前构件参数列表
		List<Map<String, Object>> params = execution.getJob().getModel()
				.getConfig().getParams();
		String batchNumber = "";
		String dataclassid = "";

		for (Map<String, Object> map : params) {
			if ("batchNumber".equals(map.get("name"))) {
				batchNumber = (String) map.get("value");
			}
			if ("dataclassid".equals(map.get("name"))) {
				dataclassid = (String) map.get("value");
			}
		}
		// 获取当前构件配置参数
		Map<String, Object> param = new HashMap<String, Object>();
		param.put("dataclassid", dataclassid.replace("'", ""));
		// 资料集id
		// String batchNumber = (String) params.get(0).get("dataclassid");
		// 根据资料集id获取数据库连接信息
		HashMap<String, Object> targetMap = (HashMap<String, Object>) session
				.createDySQLQuery("DBConnect.DBInfo", param)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();// 查询数据库连接信息
		String tableName = (String) targetMap.get("dataclassid");
		String url = "";
		if ("ORACLE".equals(targetMap.get("database_type"))) {
			url = "jdbc:oracle:thin:@" + targetMap.get("db_server_ip") + ":"
					+ targetMap.get("db_server_port") + "/"
					+ targetMap.get("database_name");
		} else if ("MYSQL".equals(targetMap.get("database_type"))) {
			url = "jdbc:mysql://" + targetMap.get("db_server_ip") + ":"
					+ targetMap.get("db_server_port") + "/"
					+ targetMap.get("database_name");
		} else if ("SQLSERVER".equals(targetMap.get("database_type"))) {
			url = "jdbc:microsoft:sqlserver://" + targetMap.get("db_server_ip")
					+ ":" + targetMap.get("db_server_port") + ";DatabaseName="
					+ targetMap.get("database_name");
		} else if ("POSTGRESQL".equals(targetMap.get("database_type"))) {
			url = "jdbc:postgresql://" + targetMap.get("db_server_ip") + ":"
					+ targetMap.get("db_server_port") + "/"
					+ targetMap.get("database_name");
		}
		String driver = (String) targetMap.get("database_driver");
		String username = (String) targetMap.get("db_username");
		String password = (String) targetMap.get("db_password");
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
			PreparedStatement countPrep = connection
					.prepareStatement("select count(*) from " + tableName
					// + " where batch_id=?");
							+ " where sysidentifier='N' ");
			// countPrep.setString(1, batchNumber);
			ResultSet countSet = countPrep.executeQuery();
			Long totalCount = 0L;
			while (countSet.next()) {
				totalCount = countSet.getLong(1);
			}
			int page = 0;
			if (totalCount % limit == 0) {
				page = (int) (totalCount / limit);
			} else {
				page = (int) (totalCount / limit) + 1;
			}

			for (int j = 0; j < page; j++) {
				String sql = "";
				if ("ORACLE".equals(targetMap.get("database_type"))) {
					sql = "select * from " + " (" + " SELECT A.*, ROWNUM RN"
							+ " FROM (SELECT * FROM " + tableName + ") A"
							+ " WHERE ROWNUM <" + (j + 1) * limit + " )"
							+ " WHERE RN >= " + j * limit;
				} else if ("MYSQL".equals(targetMap.get("database_type"))) {
					sql = "select * from " + tableName
							+ " 1=1 limit " + limit + " offset "
							+ j * limit;
				} else if ("SQLSERVER".equals(targetMap.get("database_type"))) {

				} else if ("POSTGRESQL".equals(targetMap.get("database_type"))) {
					sql = "select * from "+tableName+" where sysidentifier='N' limit "+ limit + " offset "
							+ j * limit;
				}

				System.out.println(sql);
				prep = connection.prepareStatement(sql);
				// prep.setString(1, batchNumber);
				// 获取结果
				resultSet = prep.executeQuery();
				// 获取各个列的信息
				metaData = resultSet.getMetaData();
				//-------add 18-05-23 修改状态
				List handlerIdList = new ArrayList();
				while (resultSet.next()) {
					Map<String, FormattedEntity> map = new HashMap<String, FormattedEntity>();
					for (int i = 1; i <= metaData.getColumnCount(); i++) {
						// 列名
						String col = metaData.getColumnName(i);
						
						String x = resultSet.getString(col);
						
						int typeCode = (int) metaData.getColumnType(i);
						FormattedEntity fe = new FormattedEntity(null, x);
						if (java.sql.Types.TIMESTAMP == typeCode)
							fe.setType("timestamp");
						if (java.sql.Types.DATE == typeCode)
							fe.setType("date");
						if (java.sql.Types.INTEGER == typeCode)
							fe.setType("int");
						if (java.sql.Types.FLOAT == typeCode)
							fe.setType("float");
						if (java.sql.Types.DOUBLE == typeCode)
							fe.setType("double");
						map.put(col, fe);
						x = null;
						col = null;
					}
					if(resultSet.getString(tableName.toLowerCase()+"_id")!=null){
						handlerIdList.add(resultSet.getString(tableName.toLowerCase()+"_id"));
					}
					
					data.add(map);
					map = null;
				}
				if(handlerIdList.size()!=0){
					connection.setAutoCommit(false);
					String updateSql = "update "+tableName+" set sysidentifier='Y' where "+tableName.toLowerCase()+"_id =?";
					PreparedStatement prep1 = connection.prepareStatement(updateSql);
					for(int ii = 0; ii < handlerIdList.size();ii++){   
						prep1.setString(1,handlerIdList.get(ii).toString());   
				       
						prep1.addBatch();   
				     }   
					prep1.executeBatch();
					connection.commit();
					connection.setAutoCommit(true);
				}
				prep.close();
				resultSet.close();
			}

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
			fde.inputRow = totalCount.intValue();
			fde.outputRow = totalCount.intValue();
			fde.effectRow = 0;
			// 执行结果存放
			Map<Object, Object> retMap = new HashMap();
			retMap.put("retmsg", "已经将执行结果保存！");
			retMap.put("data", data);
			retMap.put("in", params);
			result.setStatus(Boolean.valueOf(true));
			// 存放执行结果传递给下一个节点构件
			result.getValues().putAll(retMap);
			
		} catch (Exception e) {
			e.printStackTrace();
			result.setStatus(Boolean.valueOf(false));
			return result;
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