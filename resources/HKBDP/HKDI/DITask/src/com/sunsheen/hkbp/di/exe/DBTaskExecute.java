package com.sunsheen.hkbp.di.exe;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;

import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.hkbp.dataaccess.DataAccessUtils;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class DBTaskExecute {
	public void execute(HashMap<String,Object> configInfo) throws Exception{
		boolean isException = false;
		DataAccessUtils utils = new DataAccessUtils();
		DBSession sessionJar = DataBaseUtil.getHibernateSession();
		String batch = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);
		
		String vmName = "";
		//----add 2018-11-01 增加特殊模式的模版文件
		if(configInfo.get("file_fileds")!=null&&configInfo.get("file_fileds").toString().equals("1")){//若是采用特殊模式
			vmName = Configs.get("DataInConfigs.dbInAllSpecialVmName");
			if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("querysql")){
				vmName = Configs.get("DataInConfigs.dbInAllSqlSpecialVmName");
			}else if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("view")){
				vmName = Configs.get("DataInConfigs.dbInAllViewSpecialVmName");
			}
		}else{//不采用特殊模式
			vmName = Configs.get("DataInConfigs.dbInAllVmName");
			if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("querysql")){
				vmName = Configs.get("DataInConfigs.dbInAllSqlVmName");
			}else if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("view")){
				vmName = Configs.get("DataInConfigs.dbInAllViewVmName");
			}
		}
		//获取当前时间
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//设置日期格式
        String starttime = df.format(new Date());// new Date()为获取当前系统时间
		boolean isFirst = false;
		
		String errorMsg = "";
		HashMap<String,Object> taskConfigInfo = null;
		if("Y".equals(configInfo.get("incremental").toString())){//若是增量
			//判断是不是第一次接入；若是的话，首先采用全量的方式接入
			//查看增量规则表中保存最大值的数据是否为空，若为空则说明是第一次采集
			taskConfigInfo = (HashMap<String, Object>) sessionJar.createDySQLQuery("DataAccessTaskSelect.selectICValueByConfigId",configInfo).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
			if(taskConfigInfo ==null){
				throw new Exception("没有该增量任务的增量字段配置！请检查！");
			}
			if(taskConfigInfo.get("source_field_maxvalue")==null||taskConfigInfo.get("source_field_maxvalue").equals("")
					||taskConfigInfo.get("source_field_maxvalue").toString().toLowerCase().equals("null")){//若相关字段还没有值，则说明是第一次采集
				//则先采用全量采集的方式
				//----add 2018-11-01 增加特殊模式的模版文件
				if(configInfo.get("file_fileds")!=null&&configInfo.get("file_fileds").toString().equals("1")){
					vmName = Configs.get("DataInConfigs.dbInAllSpecialVmName");
					if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("querysql")){
						vmName = Configs.get("DataInConfigs.dbInAllSqlSpecialVmName");
					}else if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("view")){
						vmName = Configs.get("DataInConfigs.dbInAllViewSpecialVmName");
					}
				}else{
					vmName = Configs.get("DataInConfigs.dbInAllVmName");
					if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("querysql")){
						vmName = Configs.get("DataInConfigs.dbInAllSqlVmName");
					}else if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("view")){
						vmName = Configs.get("DataInConfigs.dbInAllViewVmName");
					}
				}
				
				isFirst = true;
			}else{//说明不是第一次采集了，则可采用增量方式
				//----add 2018-11-01 增加特殊模式的模版文件
				if(configInfo.get("file_fileds")!=null&&configInfo.get("file_fileds").toString().equals("1")){
					vmName = Configs.get("DataInConfigs.dbInZLSpecialVmName");
					if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("querysql")){
						vmName = Configs.get("DataInConfigs.dbInZLSqlSpecialVmName");
					}else if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("view")){
						vmName = Configs.get("DataInConfigs.dbInZLViewSpecialVmName");
					}
				}else{
					vmName = Configs.get("DataInConfigs.dbInZLVmName");
					if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("querysql")){
						vmName = Configs.get("DataInConfigs.dbInZLSqlVmName");
					}else if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("view")){
						vmName = Configs.get("DataInConfigs.dbInZLViewVmName");
					}
				}
				//vmName = Configs.get("DataInConfigs.dbInZLVmName");
			}
		}
		String a  = this.getClass().getResource("/").getPath();
		try{
			System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[任务使用模版：]["+vmName+"]");
			if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("querysql")){
				utils.sqlTextDBAccess(configInfo.get("in_db_config_id").toString(), sessionJar.getSession(),
						"", vmName, 
						a+Configs.get("DataInConfigs.dataInVmPath"), 
						a+Configs.get("DataInConfigs.dataInXMLPath"), batch);
			}else if(configInfo.get("di_type")!=null&&configInfo.get("di_type").toString().equals("view")){
				utils.ViewDBAccess(configInfo.get("in_db_config_id").toString(), sessionJar.getSession(),
						"", vmName, 
						a+Configs.get("DataInConfigs.dataInVmPath"), 
						a+Configs.get("DataInConfigs.dataInXMLPath"), batch);
			}else{
				utils.allDataDBAccess(configInfo.get("in_db_config_id").toString(), sessionJar.getSession(),
					"", vmName, 
					a+Configs.get("DataInConfigs.dataInVmPath"), 
					a+Configs.get("DataInConfigs.dataInXMLPath"), batch);
			}
			
			System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[di-success]");
			System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[after di (success)]");
			//若是增量任务的第一次执行，则需要更新增量规则表
			if(isFirst){
				updateICConfig(sessionJar,configInfo);
				System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[after updateICConfig()]");
				//新增批次信息
				insertBatch(sessionJar,configInfo,batch,starttime,null,"Y",false,null);
			}else if("N".equals(configInfo.get("incremental").toString())){
				insertBatch(sessionJar,configInfo,batch,starttime,null,"N",false,null);
			}
		}catch(Exception e){
			System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[after di(error!)]");
			isException = true;
			errorMsg = e.getMessage();
			//e.printStackTrace();
			throw new Exception(e);
			
		}finally{
			if("Y".equals(configInfo.get("incremental").toString())){//若是增量
				//更新时间
				if(isException){
					try{
						updateICConfig(sessionJar,configInfo);
					}catch(Exception e){
						System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[updateICConfig(exception!)]:");
						System.out.println(e.getMessage());
					}
				}
			}
			if(isException){
				try{
					insertBatch(sessionJar,configInfo,batch,starttime,errorMsg,configInfo.get("incremental")==null?null:configInfo.get("incremental").toString(),true,taskConfigInfo==null?null:taskConfigInfo.get("source_field_maxvalue").toString());
				}catch(Exception e){
					System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[insertBatch(exception!)]:");
					System.out.println(e.getMessage());
				}
			}
			deleteDataFile(configInfo);
			sessionJar.clear();
		}
	}
	
	public void updateICConfig(DBSession sessionSys,HashMap<String,Object> configInfo) throws Exception{
		System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[begin updateICConfig()]");
		DBSession sessionJRK = DataBaseUtil.getHibernateSession("JRK");
		//获取目标表中增量字段最大值
		//String selectMaxSql = "select max(syssourceicvalue) as maxvalue from "+configInfo.get("target_table_name").toString().toLowerCase()+" where syssourceicvalue is not null";
		String selectMaxSql = "select max("+configInfo.get("incremental_field")+") as maxvalue from "+configInfo.get("target_table_name").toString().toLowerCase();
		//System.out.println("updateICConfigSql="+selectMaxSql);
		HashMap<String,Object> targetDataInfo = (HashMap<String, Object>)sessionJRK.createSQLQuery(selectMaxSql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		//若是日期格式，先格式化日期
		if(targetDataInfo.get("maxvalue")==null){
			System.out.println("获取最大值失败！");
			configInfo.put("hasNoIncValue", "1");
			return;
		}
		//System.out.println("------------"+targetDataInfo.get("maxvalue"));
		String fieldType = configInfo.get("incremental_type").toString().toUpperCase();
		if(fieldType.equals("DATE")||fieldType.equals("TIMESTAMP")||fieldType.equals("DATETIE")||fieldType.equals("SMALLDATETIME")||
				fieldType.equals("DATETIME2")||fieldType.equals("TIME")){
			
			if(targetDataInfo.get("maxvalue").toString().indexOf(".") != -1){
				targetDataInfo.put("maxvalue", targetDataInfo.get("maxvalue").toString().substring(0, targetDataInfo.get("maxvalue").toString().indexOf(".")));
			}else{
				targetDataInfo.put("maxvalue", targetDataInfo.get("maxvalue").toString()+"");
			}
//			SimpleDateFormat format0 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//	        String time = format0.format(targetDataInfo.get("maxvalue"));
//	        targetDataInfo.put("maxvalue", time);
		}
		
		targetDataInfo.put("in_db_config_id", configInfo.get("in_db_config_id"));
		System.out.println("maxvalue="+targetDataInfo.get("maxvalue"));
		sessionSys.createDySQLQuery("DataAccessTaskSelect.updateICValue",targetDataInfo).executeUpdate();
		System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[updateICConfig() success]");
	}
	
	public void insertBatch(DBSession sessionSys,HashMap<String,Object> configInfo,String batch,String starttime,String errorMsg,String increFlag,boolean hasException,String oldMaxValue) throws Exception{
		System.out.println("DBTaskExecute-[begin insertBatch()]");
		DBSession sessionJRK = DataBaseUtil.getHibernateSession("JRK");
		//若是出现了异常，并且如果是增量方式，先判断是否已经写过批次信息了。若是已经写过了的，则将其更新，否则新增。
		//add 2018-09-04 
		
		if(hasException){
			if("Y".equals(increFlag)){//若是增量
				editBatchMsgByIC(sessionSys,sessionJRK,configInfo,batch,starttime,errorMsg,oldMaxValue);
				return;
			}
		}
		String successNum = "0";
		//获取目标表数据量
		String selectNumSql = "select count(1) as tcount from "+configInfo.get("target_table_name").toString().toLowerCase();
		HashMap<String,Object> targetDataInfo = (HashMap<String, Object>)sessionJRK.createSQLQuery(selectNumSql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		//若是日期格式，先格式化日期
		if(targetDataInfo.get("tcount")!=null){
			successNum = targetDataInfo.get("tcount").toString();
		}
		HashMap<String,Object> batchMap = new HashMap<String,Object>();
		
		// 18-09-04 处理批次信息
		
		//batchMap.put("in_batch_id", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32));
		batchMap.put("in_batch_id", batch);
		batchMap.put("taskid", configInfo.get("in_db_config_id"));
		
		batchMap.put("dataclassid", configInfo.get("dataclassid"));
		batchMap.put("dataclassname", configInfo.get("dataclassname"));
		batchMap.put("successnum", successNum);
		batchMap.put("failnum", "0");
		batchMap.put("batch", batch);
		batchMap.put("starttime", starttime);
		batchMap.put("inway", "db");
		batchMap.put("batch_msg", handleErrorMsg(errorMsg));
		if(hasException){
			batchMap.put("state", Configs.get("TaskExeConfig.error"));
		}else{
			batchMap.put("state", Configs.get("TaskExeConfig.success"));
		}
		batchMap.put("correctionnum", "0");
		if(configInfo.get("hasNoIncValue")!=null){
			if(configInfo.get("hasNoIncValue").toString().equals("1")){//若查询增量字段最大值为空
				if(!successNum.equals("0")){
					//说明该任务为增量类型并第一次以全量执行，且配置的增量字段没有值
					batchMap.put("correctionnum", "增量字段无值");
				}
				
			}
		}
		sessionSys.createDySQLQuery("BatchMgr.initBatchWithMsg",batchMap).executeUpdate();
		System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[begin insertBatch()]");
	}
	
	public void deleteDataFile(HashMap<String,Object> configInfo){
		String filePath = Configs.get("DataInConfigs.datainfilepath")+configInfo.get("in_db_config_id")+".csv";
		File file = new File(filePath);
		if(file.exists() && file.isFile()){//若文件存在
			if(file.delete()){
				System.out.println("删除数据文件："+filePath+"成功！");
			}else{
				System.out.println("删除数据文件："+filePath+"失败！");
			}
		}else{
			System.out.println("删除数据文件："+filePath+"失败！文件不存在！");
		}
	}
	
	public String handleErrorMsg(String errorMsg){
		System.out.println("DBTaskExecute-[begin handleErrorMsg()]");
		StringBuffer sb = new StringBuffer();
		try{
			if(errorMsg == null){
				return null;
			}
			sb.append("<![CDATA[");
			//获取当前系统的换行符
			String lineS = System.getProperty("line.separator");
			String errorMsgs[] = errorMsg.split(lineS);
			String filterStrings[] = Configs.get("TaskExeConfig.filterString").split(",");
			//循环剔除一些无用的信息
			for (String string : errorMsgs) {
				//
				boolean hasFString = false;
				for (String fstring : filterStrings) {
					if(string.indexOf(fstring)>=0){
						hasFString = true;
						break;
					}
				}
				if(!hasFString){
					sb.append(string).append(lineS);
				}
			}
			sb.append("]]>");
		}catch(Exception e){
			System.out.println("DBTaskExecute-[handleErrorMsg() error!]");
			e.printStackTrace();
			return null;
		}
		System.out.println("DBTaskExecute-[handleErrorMsg() success]");
		return sb.toString();
	}
	
	public void editBatchMsgByIC(DBSession sessionSys,DBSession sessionJRK,HashMap<String,Object> configInfo,String batch,String starttime,String errorMsg,String oldMaxValue) throws Exception{
		System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[begin editBatchMsgByIC()]");
		//首先查询数据库 批次信息是否已经写入
		HashMap<String,Object> batchMsg = new HashMap<String,Object>();
		HashMap<String,Object> params = new HashMap<String,Object>();
		params.put("in_batch_id", batch);
		batchMsg = (HashMap<String, Object>) sessionSys.createDySQLQuery("BatchMgr.selectBatchById",params).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		
		HashMap<String,Object> batchMap = new HashMap<String,Object>();
		
		// 18-09-04 处理批次信息
		
		batchMap.put("batch_msg", handleErrorMsg(errorMsg));
		batchMap.put("state", Configs.get("TaskExeConfig.error"));
		batchMap.put("in_batch_id", batch);
		
		//查看异常信息中targetoutput的信息
		int numMsgBegin = errorMsg.indexOf(Configs.get("TaskExeConfig.targetTableNumMsg").toString());
		int numMsgEnd = 0;
		if(numMsgBegin<0){//若日志中还未输出，说明没有数据接入进来
			batchMap.put("successnum", "0");
		}else{
			String errorNumMsg1 = errorMsg.substring(numMsgBegin);
			String errorNumMsg = errorNumMsg1.substring(errorNumMsg1.indexOf("("), errorNumMsg1.indexOf(")"));
			String msgArray[] = errorNumMsg.split(", ");
			HashMap<String,Object> msgMaps = new HashMap<String,Object>();
			for (String string : msgArray) {
				msgMaps.put(string.split("=")[0], string.split("=")[1]);
			}
			
			if(msgMaps.get("E").equals("0")){//说明没有错误的
				//则O 的数据为接入数据量
				batchMap.put("successnum", msgMaps.get("O"));
				doUpdateSysIsNewIfTableHas(configInfo.get("in_db_config_id").toString(),configInfo.get("target_table_name").toString(),configInfo.get("incremental_field").toString(),oldMaxValue);
			}else{//说明接入失败，无数据被采集
				batchMap.put("successnum", "0");
			}
		}
		if(batchMsg==null){//若为空，说明还未写入日志
			System.out.println("[ZL-EXCEPTION-[had not in batch]]");
			
			batchMap.put("taskid", configInfo.get("in_db_config_id"));
			
			batchMap.put("dataclassid", configInfo.get("dataclassid"));
			batchMap.put("dataclassname", configInfo.get("dataclassname"));
			batchMap.put("failnum", "0");
			batchMap.put("batch", batch);
			batchMap.put("starttime", starttime);
			batchMap.put("inway", "db");
			batchMap.put("correctionnum", "0");
			sessionSys.createDySQLQuery("BatchMgr.initBatchWithMsg",batchMap).executeUpdate();
		}else{//说明已经写入了日志信息
			System.out.println("[ZL-EXCEPTION-[had in batch]]");
			sessionSys.createDySQLQuery("BatchMgr.updateBatchWithMsg",batchMap).executeUpdate();
		}
		System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id").toString()+"]-[doUpdateSysIsNewIfTableHas() success]");
	}
	
	
	public void doUpdateSysIsNewIfTableHas(String configid,String targetTableName,String incrementalField,String sourceFieldMaxValue){
		System.out.println("DBTaskExecute["+configid+"]-[begin doUpdateSysIsNewIfTableHas()]");
		DBSession sessionJRK = DataBaseUtil.getHibernateSession("JRK");
		HashMap<String,Object> targetTempTableInfo = null;
		try{
			targetTempTableInfo = (HashMap<String, Object>)sessionJRK.createSQLQuery(Configs.get("TaskExeConfig.targetTempTableSelect").toString().replace(";", configid)).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		}catch(Exception e){//若抛出异常，则说明临时表已经不存在了，即更新操作已经完成
			return ;
		}
		//重新做更新操作
		try{
			sessionJRK.createSQLQuery(Configs.get("TaskExeConfig.updateTargetByTempTable").toString().replace("aaa", targetTableName).replace("bbb", configid).replace("ccc", incrementalField).replace("ddd", sourceFieldMaxValue)).executeUpdate();	
		}catch(Exception e){
			System.out.println("DBTaskExecute["+configid+"]-[doUpdateSysIsNewIfTableHas() error!]");
			return;
		}
		System.out.println("DBTaskExecute["+configid+"]-[doUpdateSysIsNewIfTableHas() success]");
	}
	
	//----2018-11-02	执行前检查元数据是否正确
	public void checkMetaDatas(HashMap<String,Object> configInfo,DBSession session) throws Exception{
		ArrayList<HashMap<String, Object>> needChangeField = new ArrayList<HashMap<String, Object>>();
		//检查源表中的字段和字段映射中以及目标表的字段是否对应
		ArrayList<HashMap<String, Object>> fieldMappingInfo = null;
		//获取字段映射信息
		fieldMappingInfo = (ArrayList<HashMap<String, Object>>) session.createDySQLQuery("TaskExeMgr.selectFieldMappingByConfigId",configInfo).
				setResultTransformer(Transformers.TO_LIST).uniqueResult();
		//获取源字段信息
		HashMap<String, Object> sourceFieldsMap = (HashMap<String, Object>)convertObject(getSourceFieldList(configInfo,session));
		//获取目标字段信息
		HashMap<String, Object> targetFieldsMap = (HashMap<String, Object>)convertObject(getTargetFieldList(configInfo,session));
		for (int j = 0; j < fieldMappingInfo.size(); j++) {
			HashMap<String, Object> fieldMap = fieldMappingInfo.get(j);
			HashMap<String, Object> sourceFieldMap = (HashMap<String, Object>)sourceFieldsMap.get(fieldMap.get("source_field"));
			HashMap<String, Object> targetFieldMap = (HashMap<String, Object>)sourceFieldsMap.get(fieldMap.get("target_field"));
			if(sourceFieldMap.get("dataTypeName").toString().toLowerCase().equals("varchar2")){
				if(Integer.parseInt(targetFieldMap.get("columnSize").toString())<Integer.parseInt(sourceFieldMap.get("columnSize").toString())){
					System.out.println("DBTaskExecute["+configInfo.get("in_db_config_id")+"]-[检测出字段映射"+fieldMap.get("source_field").toString()+"-->"+fieldMap.get("target_field").toString()+"中，目标字段长度小于源字段长度！]");
					HashMap<String,Object> changeFieldMap = new HashMap<String,Object>();
					changeFieldMap.put("fieldName", targetFieldMap.get("columnName").toString());
					changeFieldMap.put("fieldType", targetFieldMap.get("dataTypeName").toString());
					changeFieldMap.put("fieldLength", sourceFieldMap.get("columnSize").toString());
					changeFieldMap.put("tableName", configInfo.get("target_table_name").toString());
				}
			}
			
		}
	}
	
	public List getSourceFieldList(HashMap<String,Object> configInfo,DBSession session) throws Exception{
		//获取连接信息
		HashMap paramsMap = new HashMap();
		paramsMap.put("connect_id", configInfo.get("source_connect_id"));
		HashMap connectionMapInfo = (HashMap<String, Object>) session.createDySQLQuery("ConnectionMgr.getConnMsgById",paramsMap).
				setResultTransformer(Transformers.TO_LIST).uniqueResult();
		connectionMapInfo.put("dbTableId", configInfo.get("source_table_name"));
		CommonDBUtils dbUtils = new CommonDBUtils();
		return dbUtils.getDatas(connectionMapInfo);
	}
	
	public List getTargetFieldList(HashMap<String,Object> configInfo,DBSession session) throws Exception{
		//获取连接信息
		HashMap paramsMap = new HashMap();
		paramsMap.put("connect_id", configInfo.get("target_connect_id"));
		HashMap connectionMapInfo = (HashMap<String, Object>) session.createDySQLQuery("ConnectionMgr.getConnMsgById",paramsMap).
				setResultTransformer(Transformers.TO_LIST).uniqueResult();
		connectionMapInfo.put("dbTableId", configInfo.get("target_table_name"));
		CommonDBUtils dbUtils = new CommonDBUtils();
		return dbUtils.getDatas(connectionMapInfo);
	}
	
	public Map convertObject(List objList){
		Map objMap = new HashMap();
		for (int i = 0; i < objList.size(); i++) {
			objMap.put(((Map)objList.get(i)).get("columnName"), objList.get(i));
		}
		return objMap;
	}
	
	public boolean changeTargetField(ArrayList<HashMap<String,Object>> fieldInfo){
		DBSession sessionTargetDB = DataBaseUtil.getHibernateSession("JRK");
		//修改字段的长度
		for (int i = 0; i < fieldInfo.size(); i++) {
			
			
		}
		int resultInt = sessionTargetDB.createDySQLQuery("").executeUpdate();
		return false;
	}
}
