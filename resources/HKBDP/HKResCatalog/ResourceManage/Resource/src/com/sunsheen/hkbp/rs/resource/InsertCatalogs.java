package com.sunsheen.hkbp.rs.resource;

import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.UUID;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.rs.resource.InsertCatalogs")
public class InsertCatalogs {
	@WebRemote
	public static Map<String, Object> insertCatalogs(HashMap<String, Object> formData,
			List<HashMap<String, Object>> gridData) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "执行完毕！");
		boolean reFlag = true;
		StringBuffer sb = new StringBuffer();
		String created_user_id = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String created_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		HashMap<String,Object> paramsMap = null;
		//循环
		for(int i=0;i<gridData.size();i++){

			String comCatalogId = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);//资源目录id
			paramsMap = new HashMap<String, Object>();
			//
			paramsMap.put("connectids", Configs.get("CatalogConfig.connectionid"));
			paramsMap.put("created_user_id", created_user_id);
			paramsMap.put("created_user_name", created_user_name);
			paramsMap.put("comCatalogId", comCatalogId);
			session.beginTransaction();
			HashMap<String, Object> catalogData = gridData.get(i);
			try{
				session.createDySQLQuery("CatalogsInsertMix.insertComRescatalogRecord", setComRescatalogRecordMap(paramsMap,catalogData)).executeUpdate();

				session.createDySQLQuery("CatalogsInsertMix.insertComCataTypeRelRecord", setComCataTypeRelRecordMap(paramsMap,formData,catalogData)).executeUpdate();

				insertComClassItemReal(session,paramsMap,formData,catalogData);
				//组装资料集和字段关联
				session.commit();
			}catch(Exception e){
				reFlag = false;
				e.printStackTrace();
				sb.append(catalogData.get("catalogname")+"["+catalogData.get("targetTableName")+"]:"+e.getMessage()+"\n");
				session.rollback();
			}
		}

		if(!reFlag){//说明存在错误
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上资料集新增失败。");
		}
		return retMsg;
	}

	/**
	 * 通过检验任务创建资料集
	 * @param formData
	 * @param gridData
	 * @return
	 * @throws Exception
	 */
	@WebRemote
	public static Map<String, Object> insertCatalogsAllTask() throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "执行完毕！");
		boolean reFlag = true;
		StringBuffer sb = new StringBuffer();
		String created_user_id = "1";
		String created_user_name = "管理员";
		HashMap<String, Object> formData =  new HashMap();
		formData.put("catalogType", Configs.get("CatalogConfig.rescatatypeid"));
		formData.put("sourceConnect", Configs.get("CatalogConfig.connectionid"));
		HashMap<String, Object> formDWData =  new HashMap();
		formDWData.put("catalogType", Configs.get("CatalogConfig.dwrescatatypeid"));
		formDWData.put("sourceConnect", Configs.get("CatalogConfig.dwconnectionid"));
		//查询任务所有文件
		List<HashMap<String, Object>> gridData =  session.createDySQLQuery("CatalogsInsertMix.queryTaskFiles")
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		//宽表数据
		HashMap<String, Object> rescatalogDwMap= new HashMap<>();
		HashMap<String,Object> paramsDwMap = new HashMap<>();
		List<Map<String,Object>> fieldsDwList = new ArrayList<>();
		Set<String> dwSet = new HashSet();
		HashMap<String, Object> lastparamsDwMap = new HashMap<>();
		//循环创建ods资料集
		for(int i=0;i<gridData.size();i++){
			HashMap<String,Object> paramsMap = new HashMap<String, Object>();
			String comCatalogId = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);//资源目录id
			//设置默认参数
			paramsMap.put("connectids", Configs.get("CatalogConfig.connectionid"));
			paramsMap.put("created_user_id", created_user_id);
			paramsMap.put("created_user_name", created_user_name);
			paramsMap.put("comCatalogId", comCatalogId);
			session.beginTransaction();
			HashMap<String, Object> catalogData = gridData.get(i);
			String taskId = catalogData.get("taskCreatId")+"";
			try{
				Map<String, Object> rescatalogMap = new HashMap();
				Map<String, Object> rescatalogRelMap = new HashMap();
				rescatalogMap = setComRescatalogRecordMap(paramsMap,catalogData);
				rescatalogRelMap = setComCataTypeRelRecordMap(paramsMap,formData,catalogData);
				session.createDySQLQuery("CatalogsInsertMix.insertComRescatalogRecord", rescatalogMap ).executeUpdate();
				session.createDySQLQuery("CatalogsInsertMix.insertComCataTypeRelRecord", rescatalogRelMap).executeUpdate();
				fieldsDwList.addAll(insertComClassItemRel(session,paramsMap,formData,catalogData));
				//当有新将之前的数据写入，第一次进入判断时宽表字段还没全部加入到fieldsDwList，宽表需要收集所有字段
				//因此第n次进入判断，写第n次的dw资料集信息，写第n-1次的资料集字段，通过lastparamsDwMap控制
				if(!dwSet.contains(taskId)){
					dwSet.add(taskId);
					insertDw(session, created_user_id, created_user_name, formData,
							rescatalogDwMap, paramsDwMap, fieldsDwList, taskId,lastparamsDwMap);
					lastparamsDwMap.putAll(paramsDwMap);
				}
				session.commit();
			}catch(Exception e){
				reFlag = false;
				e.printStackTrace();
				sb.append(catalogData.get("catalogname")+"["+catalogData.get("targetTableName")+"]:"+e.getMessage()+"\n");
				session.rollback();
			}
		}
		//写入最后的资料集字段关联信息
		//转成set去重
		Set<Map<String,Object>> set = new HashSet(fieldsDwList);
		List<Map<String,Object>> listWithoutDuplicates = new ArrayList<>(set);
		insertComClassItemDwRel(session,lastparamsDwMap,formData,rescatalogDwMap,listWithoutDuplicates);
		if(!reFlag){//说明存在错误
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上资料集新增失败。");
		}
		return retMsg;
	}

	private static void insertDw(DBSession session, String created_user_id,
			String created_user_name, HashMap<String, Object> formData,
			HashMap<String, Object> rescatalogDwMap,
			HashMap<String, Object> paramsDwMap, List<Map<String,Object>> fieldsDwList,String taskId, HashMap<String, Object> lastparamsDwMap)
					throws Exception {
		String dwCatalogId = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);
		//截取主任务id后6位拼接到dw宽表中
		String temp =taskId.substring(taskId.length()-6);
		paramsDwMap.put("connectids", Configs.get("CatalogConfig.dwconnectionid"));
		paramsDwMap.put("comCatalogId", dwCatalogId);
		paramsDwMap.put("created_user_id", created_user_id);
		paramsDwMap.put("created_user_name", created_user_name);
		rescatalogDwMap.put("catalogName", "任务"+temp+"宽表");
		rescatalogDwMap.put("targetTableName", "all_file_"+temp);
		rescatalogDwMap.put("tabletype", "dw");
		session.createDySQLQuery("CatalogsInsertMix.insertComRescatalogRecord", setComRescatalogRecordMap(paramsDwMap,rescatalogDwMap)).executeUpdate();
		session.createDySQLQuery("CatalogsInsertMix.insertComCataTypeRelRecord", setComCataTypeRelRecordMap(paramsDwMap,formData,rescatalogDwMap)).executeUpdate();
		//转成set去重
		Set<Map<String,Object>> set = new HashSet(fieldsDwList);
		List<Map<String,Object>> listWithoutDuplicates = new ArrayList<>(set);
		if(lastparamsDwMap.size()>0){
			insertComClassItemDwRel(session,lastparamsDwMap,formData,rescatalogDwMap,listWithoutDuplicates);
			lastparamsDwMap.clear();
			fieldsDwList.clear();
		}
		rescatalogDwMap.clear();
		paramsDwMap.clear();
	}

	@WebRemote
	public static HashMap<String,Object> checkCatalogs(HashMap<String, Object> formData,
			List<Map<String, Object>> gridData){
		DBSession session=DataBaseUtil.getHibernateSession();
		HashMap<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "执行完毕！");
		boolean reFlag = true;
		StringBuffer sb = new StringBuffer();
		for (int i = 0; i < gridData.size(); i++) {
			Map<String, Object> catalogMsg = gridData.get(i);
			Map<String, Object> checkParam = new HashMap<String, Object>();
			checkParam.put("rescatacode", catalogMsg.get("targetTableName").toString().toLowerCase());
			checkParam.put("rescataen", catalogMsg.get("targetTableName").toString().toLowerCase());
			checkParam.put("rescataname", catalogMsg.get("catalogName"));
			checkParam.put("dataclassid", catalogMsg.get("targetTableName").toString().toUpperCase()+"TAB");
			checkParam.put("dataclassname", catalogMsg.get("catalogName"));
			checkParam.put("tabletype", catalogMsg.get("tabletype"));
			//首先检查com_rescatalog_record是否有重复数据(带上schema查询)
			HashMap<String, Object> ret1 = (HashMap<String, Object>) session
					.createDySQLQuery(
							"CatalogsCheck.checkComRescatalogRecord", checkParam)
							.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
							.uniqueResult();
			if (ret1 != null && (Integer.parseInt(ret1.get("tnum").toString())>0)) {
				sb.append(checkParam.get("rescataname")+"["+checkParam.get("rescatacode")+"]:已存在！\n");
				reFlag = false;
			}
		}
		if(!reFlag){//说明存在错误
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "检查完毕！有错误！其中:\n"+sb.toString());
		}else{
			retMsg.put("retFormData", formData);
			retMsg.put("retGridData", gridData);
		}

		return retMsg;
	}

	public static void insertComClassItemReal(DBSession session,HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> catalogData) throws Exception{
		//获取所有字段信息
		//DBSession session2 = DataBaseUtil.getHibernateSession();
		Map parMap = new HashMap();
		parMap.put("connect_id", formData.get("sourceConnect"));
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", parMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		connectMap.put("dbTableId", catalogData.get("sourceTableName"));
		//session2.close();
		CommonDBUtils util = new CommonDBUtils();
		List fieldsDatas = null;
		try {
			fieldsDatas = (List)util.getDatas(connectMap).get(0).get("resultInfo");
			if(fieldsDatas.size()==0){
				throw new Exception("获取到的字段信息为空");
			}
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			System.out.println("ERROR-获取源表字段信息失败");
			e.printStackTrace();
			throw new Exception("ERROR-获取源表字段信息失败!"+e.getMessage());
		}
		for (int i = 0; i < fieldsDatas.size(); i++) {
			session.createDySQLQuery("CatalogsInsert.comClassItemRelInsert", setComClassItemRelMap(paramsData,formData,catalogData,(HashMap)fieldsDatas.get(i))).executeUpdate();
		}

	}
	/**
	 * 写入com_class_item_rel表
	 * 1.查询源表字段
	 * 2.遍历字段写入关系表
	 * @param session
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 * @throws Exception
	 */
	public static List insertComClassItemRel(DBSession session,HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData) throws Exception{
		//获取所有字段信息
		//DBSession session2 = DataBaseUtil.getHibernateSession();
		Map parMap = new HashMap();
		parMap.put("connect_id", formData.get("sourceConnect"));
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", parMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		connectMap.put("dbTableId", gridData.get("sourceTableName"));
		//session2.close();
		CommonDBUtils util = new CommonDBUtils();
		List retList = new ArrayList<>();
		List<Map<String,Object>> fieldsDatas = null;
		try {
			fieldsDatas = (List<Map<String, Object>>) util.getDatas(connectMap).get(0).get("resultInfo");
			//添加默认的字段
			Map<String, Object> taskMap = new HashMap<String, Object>();
			taskMap.put("tablename_en", fieldsDatas.get(0).get("tablename_en"));
			taskMap.put("name_item", "task_create_id");
			taskMap.put("datatype", "varchar2");
			taskMap.put("length", 64);
			taskMap.put("remarks", 0);
			Map<String, Object> taskExeMap = new HashMap<String, Object>();
			taskExeMap.put("tablename_en", fieldsDatas.get(0).get("tablename_en"));
			taskExeMap.put("name_item", "task_execution_id");
			taskExeMap.put("datatype", "varchar2");
			taskExeMap.put("length", 64);
			taskExeMap.put("remarks", "子任务id");
			taskExeMap.put("sequence", 1);
			if(fieldsDatas.size()==0){
				throw new Exception("获取到的字段信息为空");
			}
			fieldsDatas.add(taskMap);
			fieldsDatas.add(taskExeMap);
			for (int i = 0; i < fieldsDatas.size(); i++) {
				session.createDySQLQuery("CatalogsInsert.comClassItemRelInsert", setComClassItemRelMap(paramsData,formData,gridData,(HashMap)fieldsDatas.get(i))).executeUpdate();
			}
			retList.addAll(fieldsDatas);
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			System.out.println("ERROR-获取源表字段信息失败");
			e.printStackTrace();
			throw new Exception("ERROR-获取源表字段信息失败!"+e.getMessage());
		}
		return retList;
	}

	public static void insertComClassItemDwRel(DBSession session,HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData,List<Map<String,Object>> fieldsDatas) throws Exception{
		try {
			for (int i = 0; i < fieldsDatas.size(); i++) {
				session.createDySQLQuery("CatalogsInsert.comClassItemRelInsert", setComClassItemRelMap(paramsData,formData,gridData,fieldsDatas.get(i))).executeUpdate();
			}
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			System.out.println("ERROR-获取源表字段信息失败");
			e.printStackTrace();
			throw new Exception("ERROR-获取源表字段信息失败!"+e.getMessage());
		}
	}


	/**
	 * 设置 com_rescatalog_record 表的参数
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 */
	public static HashMap<String,Object> setComRescatalogRecordMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> gridData){
		HashMap<String,Object> comRescatalogRecordMap = new HashMap<String,Object>();
		comRescatalogRecordMap.put("comrescatalogid", paramsData.get("comCatalogId"));
		comRescatalogRecordMap.put("rescatacode", gridData.get("targetTableName"));
		comRescatalogRecordMap.put("rescataen", gridData.get("targetTableName"));
		comRescatalogRecordMap.put("rescataname", gridData.get("catalogName"));
		comRescatalogRecordMap.put("tabletype", gridData.get("tabletype"));
		//comRescatalogRecordMap.put("dataclassid", paramsData.get("tableCode"));
		comRescatalogRecordMap.put("dataclassname", gridData.get("catalogName"));
		comRescatalogRecordMap.put("memo", gridData.get("catalogName"));
		comRescatalogRecordMap.put("extend2", "KBDB");
		comRescatalogRecordMap.put("extend3", paramsData.get("connectids"));
		comRescatalogRecordMap.put("extend4", gridData.get("taskCreateId"));//根任务id
		comRescatalogRecordMap.put("extend5", gridData.get("taskExeId"));//子任务id
		comRescatalogRecordMap.put("created_user_id", paramsData.get("created_user_id"));
		comRescatalogRecordMap.put("created_user_name", paramsData.get("created_user_name"));
		comRescatalogRecordMap.put("last_updated_user_id", paramsData.get("created_user_id"));
		comRescatalogRecordMap.put("last_updated_user_name", paramsData.get("created_user_name"));
		return comRescatalogRecordMap;
	}

	/**
	 * 设置 com_cata_type_rel_record 表的参数 
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 */
	public static HashMap<String, Object> setComCataTypeRelRecordMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData){
		HashMap<String, Object> comCataTypeRelRecordMap = new HashMap<String, Object>();
		comCataTypeRelRecordMap.put("rescatatypeid", formData.get("catalogType"));
		comCataTypeRelRecordMap.put("rescataid", paramsData.get("comCatalogId"));
		comCataTypeRelRecordMap.put("rescataname", gridData.get("catalogName"));
		comCataTypeRelRecordMap.put("tabletype", gridData.get("tabletype"));
		comCataTypeRelRecordMap.put("created_user_id", paramsData.get("created_user_id"));
		comCataTypeRelRecordMap.put("created_user_name", paramsData.get("created_user_name"));
		comCataTypeRelRecordMap.put("last_updated_user_id", paramsData.get("created_user_id"));
		comCataTypeRelRecordMap.put("last_updated_user_name", paramsData.get("created_user_name"));
		return comCataTypeRelRecordMap;
	}

	/**
	 * 设置 com_class_item_rel 表的参数
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 */
	public static HashMap<String, Object> setComClassItemRelMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> catalogData,Map<String, Object> fieldsData){
		HashMap<String, Object> comClassItemRelMap = new HashMap<String, Object>();
		comClassItemRelMap.put("rescataid", paramsData.get("comCatalogId"));
		comClassItemRelMap.put("dataitemid", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32));
		comClassItemRelMap.put("name", fieldsData.get("remarks"));
		comClassItemRelMap.put("name_en", fieldsData.get("name_item").toString().toLowerCase());
		comClassItemRelMap.put("name_item", fieldsData.get("name_item").toString().toLowerCase());
		comClassItemRelMap.put("memo", fieldsData.get("remarks"));
		comClassItemRelMap.put("sequence", fieldsData.get("sequence"));
		comClassItemRelMap.put("created_user_id", paramsData.get("created_user_id"));
		comClassItemRelMap.put("created_user_name", paramsData.get("created_user_name"));
		comClassItemRelMap.put("last_updated_user_id", paramsData.get("created_user_id"));
		comClassItemRelMap.put("last_updated_user_name", paramsData.get("created_user_name"));
		String datatype = fieldsData.get("datatype").toString().toLowerCase();

		comClassItemRelMap.put("length", fieldsData.get("length").toString());
		//处理类型为number的情况
		if(datatype.toLowerCase().equals("number")||datatype.toLowerCase().equals("numeric")||datatype.toLowerCase().equals("decimal")){
			if(!fieldsData.get("columnPrecision").toString().equals("0")){//若指定了精度，则添加括号
				if(!fieldsData.get("columnScale").toString().equals("0")){
					datatype = datatype+"("+fieldsData.get("columnPrecision").toString()+","+fieldsData.get("columnScale").toString()+")";
				}else{
					datatype = datatype+"("+fieldsData.get("columnPrecision").toString()+")";
				}
				comClassItemRelMap.put("length", fieldsData.get("columnPrecision").toString());
			}else{//没有指定精度
				comClassItemRelMap.put("length", "");
			}
		}
		/*
		if(null!=fieldsData.get("columnScale")){
			//处理类型为number的情况
			if(){

			}
			int scaleNum = Integer.parseInt(fieldsData.get("columnScale").toString());
			if(scaleNum!=0){
				if(datatype.equals("number")){
					if(fieldsData.get("columnPrecision").toString()!="0"){
						datatype = datatype+"("+fieldsData.get("columnPrecision").toString()+","+scaleNum+")";
						comClassItemRelMap.put("length", fieldsData.get("columnPrecision").toString());
					}else{
						comClassItemRelMap.put("length", "");
					}

				}
			}
		}
		 */
		comClassItemRelMap.put("datatype", datatype);

		comClassItemRelMap.put("data_item_memo", fieldsData.get("remarks"));
		return comClassItemRelMap;
	}
	@WebRemote
	public Map<String,Object> insert(){
		Map<String, Object> ret = new HashMap();
		ret.put("retcode", "1");
		ret.put("retmsg", "操作成功！");
		//1.查询所有任务
		DBSession session=DataBaseUtil.getHibernateSession();
		List<Map<String, Object>> itemList =  session.createDySQLQuery("CatalogsInsertMix.queryAllTaskItem")
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		Map<String, List<Map<String, Object>>> tableMap = new HashMap<>();
		//按表名分组{表名1：[{connetion_id,create_task_id,task_execution_id,rescataname,rescatacode,name_item ,name,},...],表名2：...}
		for(Map<String, Object> item:itemList){
			String tableName = item.get("rescatacode")+"";
			if (!tableMap.containsKey(tableName)) {
				tableMap.put(tableName, new ArrayList<>());
			}
			tableMap.get(tableName).add(item);
		}
		for(Map.Entry<String, List<Map<String, Object>>> entry : tableMap.entrySet()) {
			String key = entry.getKey();
			List<Map<String, Object>> tableItemList = entry.getValue();
			syncWithUpsert(tableItemList,session);
		}
		return ret ;
	}

	public void syncWithUpsert(List<Map<String,Object>> fieldMapSet,DBSession session) {
		String uniqueKey = fieldMapSet.get(0).get("rescatacode")+"";
		try  {
			//获取数据库连接
			CommonDBUtils dbutil = new CommonDBUtils();
			Map<String, Object> srcQueryMap= new HashMap();
			srcQueryMap.put("connect_id", "");
			Map<String, Object> dwQueryMap= new HashMap();	
			dwQueryMap.put("connect_id","");
			Map<String, Object> odsQueryMap= new HashMap();	
			odsQueryMap.put("connect_id","");
			HashMap srcParam = (HashMap) session.createDySQLQuery("TaskExeMgr4KBDB.queryConnById",srcQueryMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();;
			Connection srcConn = dbutil.getDBConnection(srcParam);
			HashMap dwParam = (HashMap) session.createDySQLQuery("TaskExeMgr4KBDB.queryConnById",dwQueryMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();;
			Connection dwConn = dbutil.getDBConnection(dwParam);
			HashMap odsParam = (HashMap) session.createDySQLQuery("TaskExeMgr4KBDB.queryConnById",dwQueryMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();;
			Connection odsConn = dbutil.getDBConnection(odsParam);

			Map<String, String> SqlsMap = buildSqls(uniqueKey,fieldMapSet);
			String selectSql= SqlsMap.get("querySql");
			String upsertSql= SqlsMap.get("upsertSql");
			String dwupsertSql= SqlsMap.get("dwupsertSql");
			PreparedStatement selectStmt = srcConn.prepareStatement(selectSql);
			ResultSet rs = selectStmt.executeQuery();
			PreparedStatement odsupsertStmt = odsConn.prepareStatement(upsertSql);
			PreparedStatement dwupsertStmt = dwConn.prepareStatement(dwupsertSql);
			dwConn.setAutoCommit(false);
			odsConn.setAutoCommit(false);
			int batchSize = 0;

			while (rs.next()) {
				// 设置UPSERT参数
				int paramIndex = 1;
				String uniqueID = generateRowID(rs);
				//最先设置id
				odsupsertStmt.setObject(paramIndex++, uniqueID);
				dwupsertStmt.setObject(paramIndex, uniqueID);
				odsupsertStmt.setObject(paramIndex++,fieldMapSet.get(0).get("task_create_id"));
				dwupsertStmt.setObject(paramIndex,fieldMapSet.get(0).get("task_create_id"));
				odsupsertStmt.setObject(paramIndex++,fieldMapSet.get(0).get("task_execution_id"));
				dwupsertStmt.setObject(paramIndex,fieldMapSet.get(0).get("task_execution_id"));
				//设置其他字段参数
				for (Map<String, Object> mappingCfg : fieldMapSet) {
					String srctField = mappingCfg.get("name_item")+"";
					paramIndex++;				
					odsupsertStmt.setObject(paramIndex, rs.getObject(srctField));
					dwupsertStmt.setObject(paramIndex, rs.getObject(srctField));
				}
				// 设置ON CONFLICT条件值
				// 设置UPDATE字段
				for (Map<String, Object> mappingCfg : fieldMapSet) {
					String srctField = mappingCfg.get("name_item")+"";
					paramIndex++;
					odsupsertStmt.setObject(paramIndex, rs.getObject(srctField));
					dwupsertStmt.setObject(paramIndex, rs.getObject(srctField));
				}

				odsupsertStmt.addBatch();
				if (++batchSize % 1000 == 0) {
					odsupsertStmt.executeBatch();
					dwupsertStmt.executeBatch();
					odsConn.commit();
					dwConn.commit();
				}
			}
			odsupsertStmt.executeBatch();
			dwupsertStmt.executeBatch();
			odsConn.commit();
			dwConn.commit();
		}catch(Exception e){
			e.printStackTrace();
		}
	}
	/**
	 * 拼接所有列生成id
	 * @param rs
	 * @return
	 * @throws Exception
	 */
	private String generateRowID(ResultSet rs) throws Exception{
		// 1. 拼接所有列值
		StringJoiner joiner = new StringJoiner("");
		ResultSetMetaData meta = rs.getMetaData();
		for (int i = 1; i <= meta.getColumnCount(); i++) {
			Object value = rs.getObject(i);
			joiner.add(value != null ? value.toString() : "NULL");
		}
		// 2. 生成MD5哈希
		MessageDigest md = MessageDigest.getInstance("MD5");
		byte[] hash = md.digest(joiner.toString().getBytes("UTF-8"));

		// 3. 转换为32位十六进制字符串
		StringBuilder hexString = new StringBuilder();
		for (byte b : hash) {
			hexString.append(String.format("%02x", b));
		}
		return hexString.toString();
	}

	/**
	 * 生成插入语句
	 * @param targetTable
	 * @param uniqueKey
	 * @param fieldMapSet
	 * @return
	 */
	private Map<String,String> buildSqls(String uniqueKey,
			List<Map<String,Object>> fieldMapSet) {
		Map<String,String> ret = new HashMap<>();
		String upsertSql = "";
		String dwupsertSql = "";
		String querySql = "";
		String fields = uniqueKey+",task_create_id,task_execution_id";
		String queryfields = "";
		String placeholder = "?";
		String table = fieldMapSet.get(0).get("rescatacode")+"";
		String updateClause = "";
		for(Map<String,Object> cfg:fieldMapSet){
			if(!"task_create_id".equals(cfg.get("name_item")+"")&&!"task_execution_id".equals(cfg.get("name_item")+"")){
				fields = fields+","+cfg.get("name_item");
				queryfields = queryfields+","+cfg.get("name_item");
				placeholder = placeholder+",?";
				updateClause = updateClause+","+cfg.get("name_item")+"=?";
			}
		}
		//去除开头逗号
		queryfields = queryfields.substring(1);
		//默认写死的从tdm10模式读
		querySql = "select "+queryfields+" from "+"tdm10."+table;
		updateClause = updateClause.substring(1);
		upsertSql =String.format(
				"INSERT INTO %s (%s) VALUES (%s) " +
						"ON CONFLICT (%s) DO UPDATE SET %s",
						table, fields, placeholder, uniqueKey, updateClause
				);
		String taskId = fieldMapSet.get(0).get("create_task_id")+"";
		String temp =taskId .substring(taskId.length()-6);
		String dwtable = "all_file_"+temp;
		dwupsertSql =String.format(
				"INSERT INTO %s (%s) VALUES (%s) " +
						"ON CONFLICT (%s) DO UPDATE SET %s",
						dwtable, fields, placeholder, uniqueKey, updateClause
				);
		ret.put("querySql", querySql);
		ret.put("upsertSql", upsertSql);
		ret.put("dwupsertSql", dwupsertSql);
		return ret;
	}

}
