package com.sunsheen.hkbdp.hkdi.sdi;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.hkbp.di.exe.TaskExeMgr;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;
@Servlet(value = "/sdiMgrServlet.svt",anonymous = true)
public class SDIMgrServlet extends HttpServlet{
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doPost(req, resp);
	}

	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("content-type", "text/html;charset=UTF-8");
		String reqType = "";
		// 使用反射机制获取在本类中声明了的方法
		HashMap<String,Object> reqMap = null;
		HashMap<String,Object> resMap = new HashMap<String,Object>();
		resMap.put("retCode", "200");
		Method method = null;
		try {
			//解析前台传入的参数
			reqMap = requestJsonToMap(req);
			reqType = reqMap.get("reqType").toString();
			if(reqType.equals("")){
				throw new Exception("获取调用方法失败！");
			}
            // 使用反射机制获取在本类中声明了的方法
            method = getClass().getDeclaredMethod(reqType, HashMap.class);
            // 执行方法
            resMap = (HashMap<String,Object>)method.invoke(this, reqMap);
        } catch (Exception e) {
        	e.printStackTrace();
        	resMap.put("retCode", "500");
        	resMap.put("retMsg", "请求有误！"+e.getMessage());
        }
		
		PrintWriter pw = null;
		String jsonStr=JSON.toJSONString(resMap);
		
		pw = resp.getWriter();
		pw.write(jsonStr);
		pw.close();
		
	}
	
	/**
	 * 检查配置信息中增量字段是否配置正确
	 * @param reqMap
	 * @return
	 */
	public HashMap<String,Object> checkConfigIncremental(HashMap reqMap){
		//声明变量
		boolean reFlag = true;					//	标识此次批量操作是否有异常产生
		
		StringBuffer sb = new StringBuffer();	//	保存此次批量操作的所有的异常信息
		String errorIndex = "";
		String noIndex = "";
		JSONObject reqMsgMap =  (JSONObject) reqMap.get("reqData");
		JSONArray reqMsgArray = (JSONArray)reqMsgMap.get("configTaskList");
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		Connection sourceCon = null;
		
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "检查完毕！无错误");
		HashMap paramMap = new HashMap();
		paramMap.put("connect_id", reqMsgMap.get("sourceDBConnId").toString());
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", paramMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		session.close();
		CommonDBUtils commDBUtils = new CommonDBUtils();
		
		DatabaseMetaData metaData = null;
		try {
			//获取源数据库连接
			sourceCon = commDBUtils.getDBConnection(connectMap);
			metaData = sourceCon.getMetaData();
			for (int i = 0; i < reqMsgArray.size(); i++) {
				boolean isHas = false;
				boolean hasDateFlag = false;			//	标识物理表是否含有时间类型字段
				String configName = "";
				String sourceTableName = "";
				String incremenrtalField = "";
				String gridIndex = "";
				
				
				ResultSet rs = null;
				ResultSet rs2 = null;
				try{
					JSONObject configMapO = reqMsgArray.getJSONObject(i);
					
					configName = configMapO.getString("in_db_config_name");
					sourceTableName = configMapO.getString("source_table_name");
					incremenrtalField = configMapO.getString("incremental_field");
					gridIndex = configMapO.getString("grid_index");
					//获取元数据
					
					//根据表名和列获取信息
					if(CommonDBUtils.DATABASE_TYPE_ORACLE.equals(connectMap.get("database_type"))){
						rs=metaData.getColumns(null, connectMap.get("db_username").toString().toUpperCase(), sourceTableName, incremenrtalField);
					}else{
						rs=metaData.getColumns(null, null, sourceTableName, incremenrtalField);
					}
					
					while(rs.next()){
						//检查字段类型是否为时间类型
						String colType = rs.getString("TYPE_NAME").toUpperCase();
						//System.out.println("-----------------------------"+colType);
						if(colType.equals("DATE")||colType.equals("DATETIME")||colType.equals("TIME")||colType.equals("TIMESTAMP")){
							isHas = true;
						}
					}
					
					if(!isHas){//说明该列不存在于源表中或该列不为时间字段，不符合要求
						reFlag = false;
						//查询该表是否含有时间字段，若不含有则需要设置为全量
						
						if(CommonDBUtils.DATABASE_TYPE_ORACLE.equals(connectMap.get("database_type"))){
							rs2=metaData.getColumns(null, connectMap.get("db_username").toString().toUpperCase(), sourceTableName, "%");
						}else{
							rs2=metaData.getColumns(null, null, sourceTableName, "%");
						}
						
						while(rs2.next()){
							//检查字段类型是否为时间类型
							String colType2 = rs2.getString("TYPE_NAME").toUpperCase();
							//System.out.println("-----------------------------"+colType2);
							if(colType2.equals("DATE")||colType2.equals("DATETIME")||colType2.equals("TIME")||colType2.equals("TIMESTAMP")){
								hasDateFlag = true;
								break;
							}
						}
						if(!hasDateFlag){
							if(noIndex.equals("")){
								noIndex += i;
							}else{
								noIndex += (","+i);
							}
							sb.append("["+configName+"]:该配置项的源表中不含有时间类型字段！\n");
							
							continue;//------------------>若检查出该标不含有时间类型字段，则直接将其设置为全量，
						}
						if(errorIndex.equals("")){
							errorIndex += i;
						}else{
							errorIndex += (","+i);
						}
						
						sb.append("["+configName+"]:该配置项的增量字段在源表中不存在或该字段不为时间类型！请重新选择增量字段！\n");
					}
				}catch(Exception e){
					reFlag = false;
					sb.append("["+configName+"]:检查该配置项时出现异常！"+e.getMessage()+"\n");
					//e.printStackTrace();
				}finally{
					//关闭资源
					if(rs != null){
						rs.close();
					}
					if(rs2 != null){
						rs2.close();
					}
				}
				
			}
			
		} catch (Exception e) {
			reFlag = false;
			sb.append("增量字段检查出现异常！"+e.getMessage());
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}finally{
			try {
				sourceCon.close();
			} catch (SQLException e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}
		if(!reFlag){//说明存在错误
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "检查完毕！但有错误！其中:\n"+sb.toString());
			resMsgMap.put("retData",errorIndex+";"+noIndex);
		}
		
		return resMsgMap;
	}
	
	
	/**
	 * 方法名：获取某数据库下所有源表列表
	 * 请求参数：
	 * data:{
	 * 		reqType : 'getSourceTables',						//请求类型
	 * 		reqData : {											//请求数据
	 * 			sourceDBConnId : 'XXXXXX'						//源数据库连接id
	 * 		}
	 * }
	 * @param request
	 * @param response
	 * @return
	 * @throws Exception
	 */
	public HashMap<String,Object> getSourceTables(HashMap reqMap){
		JSONObject reqMsgMap =  (JSONObject) reqMap.get("reqData");
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		HashMap paramMap = new HashMap();
		paramMap.put("connect_id", reqMsgMap.get("sourceDBConnId").toString());
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", paramMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		session.close();
		CommonDBUtils commDBUtils = new CommonDBUtils();
		try {
			resMsgMap.put("retData", comboTablesToMap(commDBUtils.getFieldsWithPage(connectMap, 2)));
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "获取源表失败！失败信息："+e.getMessage());
		}
		return resMsgMap;
	}

	/**
	 *	reqType : 'saveConfigsAndTasks',						//请求类型
	 *	reqData : {											//请求数据
	 *		sourceDBType : 'ORACLE',						//源数据库类型（可选值：ORACLE、MYSQL、POSTGRES、SQLSERVER）
	 *		sourceDBConnId : 'XXXXXX',						//源数据库连接id
	 *		configTaskList : [
	 *			{
	 *				in_db_config_id	: 'CCXXXX',				//配置id
	 *				in_db_config_name : '配置名称',			//配置名称
	 *				dataclassid : 'xxxx',					//资料集id
	 *				dataclassname : '资料集名称',				//资料集名称
	 *				target_table_name : '目标表表名',			//目标表表名
	 *				source_table_name : '源数据库表名',			//源数据库表名
	 *				incremental : 'Y',						//增量方式（Y：增量；N：全量）
	 *				incremental_field : 'LAST_UPDATE_DATE',	//增量字段
	 *				descr : '备注',							//备注
	 *			},....
	 *		]
	 *	}
	 * @param reqMap
	 * @return
	 */
	public HashMap<String,Object> saveConfigsAndTasks(HashMap reqMap){
		//声明变量
		boolean reFlag = true;					//标识此次批量操作是否有异常产生
		int reFlagChild = 0;					//标识批量操作的异常是出自配置还是定时任务
		StringBuffer sb = new StringBuffer();	//	保存此次批量操作的所有的异常信息
		JSONObject reqMsgMap =  (JSONObject) reqMap.get("reqData");
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		List<HashMap<String,Object>> configsInfos = new ArrayList<HashMap<String,Object>>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "新增配置成功！");
			configsInfos = createConfigsInfo(reqMsgMap);
		if(configsInfos == null){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "获取源数据库连接失败！");
			return resMsgMap;
		}else if(configsInfos.size()==0){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "新增异常！组装配置信息失败！");
			return resMsgMap;
		}
		SDIConfigMgr sdiConfigMgr = new SDIConfigMgr();
		TaskExeMgr taskExeMgr = new TaskExeMgr();
		for (HashMap<String, Object> configMap : configsInfos) {
			if(!(boolean) configMap.get("dataFlag")){//若该条配置信息无效，则不新增该条数据,并且添加相应的错误信息到返回数据中
				reFlag = false;
				sb.append(configMap.get("dataMsg"));
				continue;
			}
			
			try {
				//新增配置信息
				sdiConfigMgr.addSDIConfig(configMap);
				reFlagChild = 1;
				//判断是否同时新增定时任务
				if(configMap.get("is_scheduling")!=null&&configMap.get("is_scheduling").equals("Y")){
					//新增定时任务
					Map<String,Object> schAddResult = taskExeMgr.addschedule((HashMap<String,Object>)configMap.get("scheData"), (HashMap<String,Object>)configMap.get("scheData"));
					if(schAddResult.get("code").toString().equals("500")||schAddResult.get("code").toString().equals("500.0")){
						throw new Exception(schAddResult.get("msg").toString());
					}
				}
				reFlagChild = 2;
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				reFlag = false;
				if(reFlagChild == 0){//说明新增配置失败
					sb.append(((Map)configMap.get("formData")).get("in_db_config_name").toString()+"["+((Map)configMap.get("formData")).get("sdiId").toString()+"]:新增配置失败："+e.getMessage()+"\n");
				}else{//说明新增定时任务失败
					sb.append(((Map)configMap.get("formData")).get("in_db_config_name").toString()+"["+((Map)configMap.get("formData")).get("sdiId").toString()+"]:新增配置成功，但配置定时任务失败："+e.getMessage()+"\n");
				}
				e.printStackTrace();
			}
		}
		if(!reFlag){//说明存在错误
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上执行失败。");
		}
		
		return resMsgMap;
	}
	
	/**
	 * 组装新增配置信息所需要的参数
	 * @return
	 */
	public List<HashMap<String,Object>> createConfigsInfo(JSONObject jsonData){
		StringBuffer sb = new StringBuffer();
		DBSession session=DataBaseUtil.getHibernateSession();//mysql的数据库连接
		Connection conn = null;
		List<HashMap<String,Object>> configsInfo = new ArrayList<HashMap<String,Object>>();
		
		HashMap<String, Object> connMap = new HashMap<String, Object>();
		//查询源表对应的所有字段信息
		connMap.put("connect_id", jsonData.get("sourceDBConnId"));
		
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", connMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		CommonDBUtils util = new CommonDBUtils();
		try {
			conn = util.getDBConnection(connectMap);//获得数据库连接
		} catch (Exception e1) {
			// TODO 自动生成的 catch 块
			try {
				conn.close();
			} catch (SQLException e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
			return null;
		}
		for (int i = 0; i < jsonData.getJSONArray("configTaskList").size(); i++) {//对每一个配置进行数据组装
			//变量声明
			boolean dataFlag = true;	//表名这条配置信息是否有效
			String dataMsg = "";		//若这条配置信息无效，指出无效信息
			
			HashMap<String,Object> configInfo = new HashMap<String,Object>();	//存储每个配置的信息
			
			JSONObject configJson = (JSONObject) jsonData.getJSONArray("configTaskList").get(i);
			
			//--------------------------------------------------------------
			//首先组装 SDIConfigMgr中需要的formData
			HashMap<String,Object> formData = new HashMap<String,Object>();//SDIConfigMgr中需要的formDatas
			formData.put("sdiId", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32));
			formData.put("task_id", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32));
			configJson.put("in_db_config_id", formData.get("sdiId"));
			configJson.put("task_id", formData.get("task_id"));
			formData.put("in_db_config_name", configJson.get("in_db_config_name"));
			formData.put("dataclassid", configJson.get("comrescatalogid"));
			formData.put("dataclassname", configJson.get("dataclassname"));
			formData.put("source_connect_id", jsonData.get("sourceDBConnId"));
			formData.put("source_table_name", configJson.get("source_table_name"));
			formData.put("incremental", configJson.get("incremental"));
			formData.put("incremental_type", "DATE");
			formData.put("incremental_field", configJson.get("incremental_field"));
			formData.put("is_contain_file", "N");
			formData.put("file_fileds", "0");
			formData.put("descr", configJson.get("descr"));
			//之后组装SDIConfigMgr中需要的gridData
			
			List<Map<String,Object>> gridData = new ArrayList<Map<String,Object>>();
			//首先根据资料集id获取字段信息
			HashMap<String, Object> dataMap = new HashMap<String, Object>();
			dataMap.put("id", configJson.get("comrescatalogid"));
			gridData = session.createDySQLQuery("SDIConfigMgrSql.classItem",dataMap).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询该资料集对应的所有字段
			
			
			Map<String, Object> sourceFieldResult = null;
			try {
				//优化，不通过频繁创建连接的方式！！！
				connectMap.put("dbTableId", configJson.get("source_table_name"));
				sourceFieldResult = util.getDatasInMapWithConn(connectMap,conn);
				if(sourceFieldResult.get("retcode").toString().equals("0")){//获取信息出现异常
					throw new Exception(sourceFieldResult.get("retmsg").toString());
				}
				//组装gridData
				for (Map<String, Object> map : gridData) {
					String fieldName = map.get("target_field").toString();
					Map<String, Object> sourceMaps = (Map<String, Object>) sourceFieldResult.get("retdata");
					Map<String, Object> sourceMap = (Map<String, Object>) sourceMaps.get(fieldName.toLowerCase());
					if(sourceMap==null||sourceMap.size()==0){
						sourceMap = (Map<String, Object>) sourceMaps.get(fieldName.toUpperCase());
					}
					if(sourceMap==null||sourceMap.size()==0){
						throw new Exception("字段"+fieldName+"在源表不存在！");
					}
					map.put("in_config_fieldmapping_id", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32));
					map.put("source_field", sourceMap.get("name_item").toString());
					map.put("source_field_name", sourceMap.get("remarks").toString());
					map.put("source_field_type", sourceMap.get("datatype").toString());
					String types = sourceMap.get("datatype").toString().toLowerCase();
					if(types.contains("number")||types.contains("int")||types.contains("float")||types.contains("numeric")){
						map.put("source_field_length", sourceMap.get("columnPrecision").toString());
					}else{
						map.put("source_field_length", sourceMap.get("length").toString());
					}
					
				}
				
				
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				dataFlag = false;
				dataMsg = formData.get("in_db_config_name")+"["+formData.get("sdiId")+"]:"+e.getMessage()+"\n";
				e.printStackTrace();
			}
			
			//若需要配置定时任务，则组装定时任务参数
			HashMap<String,Object> scheData = new HashMap<String,Object>();	//存储每个配置的信息
			configInfo.put("is_scheduling", "");
			if(configJson.get("is_scheduling")!=null&&configJson.get("is_scheduling").toString().equals("Y")){
				configInfo.put("is_scheduling", configJson.get("is_scheduling"));
				scheData.put("jobGroup", configJson.get("jobGroup"));
				scheData.put("jobCron", configJson.get("jobCron"));
				scheData.put("jobDesc", configJson.get("jobDesc"));
				//组装参数
				try {
					createScheDataMap(configJson,scheData);
				} catch (Exception e) {
					// TODO 自动生成的 catch 块
					dataFlag = false;
					dataMsg = formData.get("in_db_config_name")+"["+formData.get("sdiId")+"]:"+e.getMessage()+"\n";
					e.printStackTrace();
				}
			}
			
			configInfo.put("formData", formData);
			configInfo.put("gridData", gridData);
			//定时任务
			configInfo.put("scheData", scheData);
			
			configInfo.put("dataFlag", dataFlag);
			configInfo.put("dataMsg", dataMsg);
			configsInfo.add(configInfo);
		}
		try {
			conn.close();
		} catch (SQLException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
		
		return configsInfo;
	}
	
	public HashMap<String,Object> createScheDataMap(JSONObject configJson,HashMap<String,Object> scheData) throws Exception{
		try{
			scheData.put("author", com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername());
			scheData.put("alarmEmail", "");
			scheData.put("executorRouteStrategy", Configs.get("DataInTaskConfigs.executorRouteStrategy"));
			scheData.put("executorHandler", Configs.get("DataInTaskConfigs.executorHandler"));
			scheData.put("executorParam", configJson.get("in_db_config_id"));
			scheData.put("executorBlockStrategy", Configs.get("DataInTaskConfigs.executorBlockStrategy"));
			scheData.put("executorFailStrategy", Configs.get("DataInTaskConfigs.executorFailStrategy"));
			scheData.put("glueType", Configs.get("DataInTaskConfigs.glueType"));
			scheData.put("childJobKey", "");
			scheData.put("jobInfoId", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32));
			scheData.put("task_config_id", configJson.get("task_id"));
		}catch(Exception e){
			throw new Exception("组装定时任务参数失败！"+e.getMessage());
		}
		return scheData;
	}
	
	public HashMap requestJsonToMap(HttpServletRequest request) throws Exception{
		
		BufferedReader streamReader = new BufferedReader( new InputStreamReader(request.getInputStream(), "UTF-8"));
		StringBuilder responseStrBuilder = new StringBuilder();
		String inputStr;
		while ((inputStr = streamReader.readLine()) != null){
			responseStrBuilder.append(inputStr);
		}
		return JSONObject.parseObject(responseStrBuilder.toString(), HashMap.class); 
	}
	
	public HashMap<String,Object> comboTablesToMap(List<Map<String, Object>> tableList) throws Exception{
		HashMap<String,Object> tableMaps = new HashMap<String,Object>();
		//
		for (Map<String, Object> map : tableList) {
			tableMaps.put(map.get("code").toString(), map.get("code").toString());
		}
		return tableMaps;
	}
	
	/**
	 * 批量更新任务cron表达式接口
	 * @param reqMap
	 * @return
	 */
	public HashMap<String,Object> updateTasksCron(HashMap reqMap){
		//声明变量
		boolean reFlag = true;					//标识此次批量操作是否有异常产生
		
		StringBuffer sb = new StringBuffer();	//	保存此次批量操作的所有的异常信息
		JSONObject reqMsgMap =  (JSONObject) reqMap.get("reqData");
		String cronValue = reqMsgMap.get("cronValue").toString();
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		List<HashMap<String,Object>> configsInfos = new ArrayList<HashMap<String,Object>>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "更新成功！");
		TaskExeMgr taskExeMgr = new TaskExeMgr();
		for (int i = 0; i < reqMsgMap.getJSONArray("taskList").size(); i++) {
			JSONObject configJson = (JSONObject) reqMsgMap.getJSONArray("taskList").get(i);
			HashMap<String,Object> taskConfigsMap = createTaskInfoMap(configJson,cronValue);
			try {
				//修改任务cron
				Map<String,Object> schUpdateResult = taskExeMgr.reschedule(taskConfigsMap);
				if(schUpdateResult.get("code").toString().equals("500")||schUpdateResult.get("code").toString().equals("500.0")){
					throw new Exception(schUpdateResult.get("msg").toString());
				}
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				reFlag = false;
				sb.append(configJson.get("jobDesc").toString()+"["+configJson.get("id").toString()+"]:修改定时任务失败："+e.getMessage()+"\n");
				e.printStackTrace();
			}
		}
		if(!reFlag){//说明存在错误
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上执行失败。");
		}
		
		return resMsgMap;
	}
	
	/**
	 * 批量暂停任务接口
	 * @param reqMap
	 * @return
	 */
	public HashMap<String,Object> parseTasks(HashMap reqMap){
		//声明变量
		boolean reFlag = true;					//标识此次批量操作是否有异常产生
		
		StringBuffer sb = new StringBuffer();	//	保存此次批量操作的所有的异常信息
		JSONObject reqMsgMap =  (JSONObject) reqMap.get("reqData");
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "更新成功！");
		TaskExeMgr taskExeMgr = new TaskExeMgr();
		for (int i = 0; i < reqMsgMap.getJSONArray("taskList").size(); i++) {
			JSONObject configJson = (JSONObject) reqMsgMap.getJSONArray("taskList").get(i);
			HashMap<String,Object> taskConfigsMap = new HashMap<String,Object>();
			taskConfigsMap.put("id", configJson.get("id").toString());
			taskConfigsMap.put("task_config_id", configJson.get("task_config_id").toString());
			try {
				//暂停定时任务
				Map<String,Object> schUpdateResult = taskExeMgr.pauseschedule(taskConfigsMap);
				if(schUpdateResult.get("code").toString().equals("500")||schUpdateResult.get("code").toString().equals("500.0")){
					throw new Exception(schUpdateResult.get("msg").toString());
				}
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				reFlag = false;
				sb.append(configJson.get("jobDesc").toString()+"["+configJson.get("id").toString()+"]:暂停定时任务失败："+e.getMessage()+"\n");
				e.printStackTrace();
			}
		}
		if(!reFlag){//说明存在错误
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上执行失败。");
		}
		
		return resMsgMap;
	}
	
	/**
	 * 批量恢复任务接口
	 * @param reqMap
	 * @return
	 */
	public HashMap<String,Object> resumeTasks(HashMap reqMap){
		//声明变量
		boolean reFlag = true;					//标识此次批量操作是否有异常产生
		
		StringBuffer sb = new StringBuffer();	//	保存此次批量操作的所有的异常信息
		JSONObject reqMsgMap =  (JSONObject) reqMap.get("reqData");
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "更新成功！");
		TaskExeMgr taskExeMgr = new TaskExeMgr();
		for (int i = 0; i < reqMsgMap.getJSONArray("taskList").size(); i++) {
			JSONObject configJson = (JSONObject) reqMsgMap.getJSONArray("taskList").get(i);
			HashMap<String,Object> taskConfigsMap = new HashMap<String,Object>();
			taskConfigsMap.put("id", configJson.get("id").toString());
			taskConfigsMap.put("task_config_id", configJson.get("task_config_id").toString());
			try {
				//恢复定时任务
				Map<String,Object> schUpdateResult = taskExeMgr.resumeschedule(taskConfigsMap);
				if(schUpdateResult.get("code").toString().equals("500")||schUpdateResult.get("code").toString().equals("500.0")){
					throw new Exception(schUpdateResult.get("msg").toString());
				}
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				reFlag = false;
				sb.append(configJson.get("jobDesc").toString()+"["+configJson.get("id").toString()+"]:恢复定时任务失败："+e.getMessage()+"\n");
				e.printStackTrace();
			}
		}
		if(!reFlag){//说明存在错误
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上执行失败。");
		}
		
		return resMsgMap;
	}
	
	public HashMap<String,Object> createTaskInfoMap(JSONObject configJson,String newCron){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("id", configJson.get("id"));
		resMsgMap.put("jobGroup", Double.valueOf(configJson.get("job_group").toString()));
		resMsgMap.put("jobCron", newCron);
		resMsgMap.put("jobDesc", configJson.get("job_desc"));
		resMsgMap.put("author", configJson.get("author"));
		resMsgMap.put("alarmEmail", configJson.get("alarm_email"));
		resMsgMap.put("executorRouteStrategy", configJson.get("executor_route_strategy"));
		resMsgMap.put("executorHandler", configJson.get("executor_handler"));
		resMsgMap.put("executorParam", configJson.get("executor_param"));
		resMsgMap.put("executorBlockStrategy", configJson.get("executor_block_strategy"));
		resMsgMap.put("executorFailStrategy", configJson.get("executor_fail_strategy"));
		resMsgMap.put("childJobKey", configJson.get("child_jobkey"));
		return resMsgMap;
	}
}
