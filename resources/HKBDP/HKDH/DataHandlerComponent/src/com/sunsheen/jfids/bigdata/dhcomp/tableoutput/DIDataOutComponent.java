package com.sunsheen.jfids.bigdata.dhcomp.tableoutput;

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


import java.util.Random;
import java.util.UUID;

import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedDataEffect;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.system.config.Configs;

public class DIDataOutComponent implements Component{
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
		//获取目标表的参数
		List<Map<String,Object>> targetParams = (List<Map<String,Object>>)params.get(0).get("attribute");
		
		//String tableName = ((Map)((List)params.get(0).get("attribute")).get(0)).get("dataclassid").toString().toLowerCase();
		

		//-----------------------------
		//获取连接信息
		String driver = Configs.get("DataInConfigs.didriver");
		String url = Configs.get("DataInConfigs.diurl");
		String username = Configs.get("DataInConfigs.diusername");
		String password = Configs.get("DataInConfigs.dipassword");
		Connection conn = null;
		PreparedStatement ps = null;
		int count = 0;
		try {
			Class.forName(driver);
			conn = DriverManager.getConnection(url, username, password);
			conn.setAutoCommit(false);
			
			
			for (int i = 0; i < targetParams.size(); i++) {
				String tableName = targetParams.get(i).get("dataclassid").toString().toLowerCase();
				Map<Integer, String> fieldLocation = new HashMap<>();// 保存位置的字段名
				String insertSql = createInsertSql(targetParams.get(i),params,fieldLocation);
				ps = conn.prepareStatement(insertSql);
				try {
					setPreparedStatementValueS(ps,data,fieldLocation,params);
					
//					if (++cacheCount > MAX_CACHE_COUNT) {
//						cacheCount = 0;
						ps.executeBatch();
						conn.commit();
					//}
				}catch(Exception e){
					conn.rollback();
					e.printStackTrace();
					throw new RuntimeException("数据写入表异常！",e);
				}finally{
					ps = null;
				}
				count++;
			}
			/**
			 * 统计记录
			 */
//			fde.outputRow = index;
//			fde.inputRow = index;
//			fde.effectRow = 0;
//			if (cacheCount > 0) {
//				if (ps != null) {
//					ps.executeBatch();
//				}
//				conn.commit();
//			}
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
	}
	
	public String createInsertSql(Map<String,Object> targetParams,List<Map<String,Object>> params,Map<Integer, String> fieldLocation){
		StringBuffer sql = new StringBuffer("insert into "+targetParams.get("dataclassid").toString().toLowerCase()+"(");
		int cloumNum = 0;
		//获取目标表为前面的配置信息
		List<Map<String,Object>> fieldMappingList = (List<Map<String,Object>>)params.get(1).get("attribute");
		//boolean flag = true;
		int num = 1;
		for(int i = 0;i<fieldMappingList.size();i++){
			if(fieldMappingList.get(i).get("targetTableName").toString().toLowerCase().equals(targetParams.get("dataclassid").toString().toLowerCase())){
				//if (flag) {
					sql.append(fieldMappingList.get(i).get("target_field").toString().toLowerCase()+",");
					fieldLocation.put(num++, fieldMappingList.get(i).get("targetTableName").toString().toLowerCase()+"__"+fieldMappingList.get(i).get("target_field").toString().toLowerCase());// 添加字段位置
				//	flag = false;
//				}else{
//					sql.append(","+fieldMappingList.get(i).get("target_field").toString().toLowerCase());
//					fieldLocation.put(num++, fieldMappingList.get(i).get("targetTableName").toString().toLowerCase()+"__"+fieldMappingList.get(i).get("target_field").toString().toLowerCase());// 添加字段位置
//				}
				cloumNum++;
			}
		}
		sql.append(targetParams.get("dataclassid").toString().toLowerCase()+"_id)values(");
		//boolean flag2 = true;
		for (int j = 0; j < cloumNum; j++) {
		//	if (flag2) {
				sql.append("?,");
		//		flag2 = false;
		//	}else{
		//		sql.append(",?");
		//	}
			
		}
		sql.append("?)");
		return sql.toString();
	}
	
	public void setPreparedStatementValueS(PreparedStatement ps,FormattedData data,Map<Integer, String> fieldLocation,List<Map<String,Object>> params) throws Exception{
		//循环数据
		for (int i = 0; i <data.size(); i++) {
			Map<String, FormattedEntity> rowData = data.get(i);//每一行
			for (int j = 0; j < fieldLocation.size(); j++) {
				Map sourceMsg = getSourceFieldByTargetField(fieldLocation.get(j+1),params);//获取对应的源字段信息
				String name = sourceMsg.get("sourceTableName").toString().toLowerCase()+"__"+sourceMsg.get("sourceField").toString().toLowerCase();
				String value = rowData.get(name).getValue();
				String type = rowData.get(name).getType();
				
				// 保存字段名字和字段类型
				Map<String, Object> colDate = new HashMap<>();// 保存数据
				if (value != null) {
					if ("double".equals(type)) {
						ps.setDouble(j+1, Double.parseDouble(value));
						colDate.put(fieldLocation.get(j+1), Double.parseDouble(value));

					} else if ("float".equals(type)) {
						//ps.setInt(i, Integer.parseInt(value));
						ps.setFloat(j+1, Float.parseFloat(value));
						colDate.put(fieldLocation.get(j+1), Float.parseFloat(value));

					} else if ("int".equals(type)) {
						ps.setInt(j+1, Integer.parseInt(value));
						colDate.put(fieldLocation.get(j+1), Integer.parseInt(value));

					} else if ("byte".equals(type)) {
						ps.setBytes(j+1, new String(value).getBytes());
						colDate.put(fieldLocation.get(j+1),
								new String(value).getBytes());

					} else if ("date".equals(type)) {
						ps.setDate(j+1, java.sql.Date.valueOf(value));
						colDate.put(fieldLocation.get(j+1),
								java.sql.Date.valueOf(value));

					} else if ("time".equals(type)) {
						ps.setTime(j+1, new Time(Long.parseLong(value)));
						colDate.put(fieldLocation.get(j+1),
								new Time(Long.parseLong(value)));

					} else if ("timestamp".equals(type)) {
						ps.setTimestamp(j+1, Timestamp.valueOf(value));
						colDate.put(fieldLocation.get(j+1), Timestamp.valueOf(value));

					} else {
						ps.setString(j+1, value);
						colDate.put(fieldLocation.get(j+1),
								new String(value).getBytes());

					}
				} else {
					ps.setObject(j+1, null);
				}
				
			}
			ps.setString(fieldLocation.size()+1, UUID.randomUUID().toString().replace("-", "").substring(0, 32));
			ps.addBatch();
			
		}
		
	}
	
	public Map<String,Object> getSourceFieldByTargetField(String target,List<Map<String,Object>> params){
		String targetTableName = target.split("__")[0].toLowerCase();
		String targetFieldName = target.split("__")[1].toLowerCase();
		List<Map<String,Object>> fieldMappingParams = (List<Map<String,Object>>)params.get(1).get("attribute");
		for (Map<String, Object> map : fieldMappingParams) {
			if(map.get("target_field").toString().toLowerCase().equals(targetFieldName)&&map.get("targetTableName").toString().toLowerCase().equals(targetTableName)){
				return map;
			}
		}
		return null;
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
			
			Map<Integer, String> fieldLocation
			) throws SQLException {

		// 保存字段名字和字段类型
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
		System.out.println("--------------------tsql="+sqlb+")");
		return sqlb.append(")").toString();
	}
	
	
	

}
