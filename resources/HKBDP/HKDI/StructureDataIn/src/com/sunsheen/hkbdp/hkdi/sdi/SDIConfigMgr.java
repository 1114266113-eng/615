package com.sunsheen.hkbdp.hkdi.sdi;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Name("com.sunsheen.hkbdp.hkdi.sdi.SDIConfigMgr")
public class SDIConfigMgr {
	
	private static Logger logger = LoggerFactory.getLogger(SDIConfigMgr.class);
	@WebRemote
	public Map<String, Object> addSDIConfig(HashMap<String, Object> map) throws Exception{
		
		//表单中的数据：
		HashMap<String,Object> formDatas = (HashMap<String, Object>) map.get("formData");
		//表格中的数据：
		ArrayList gridDatas = (ArrayList) map.get("gridData");
		
		DBSession session=DataBaseUtil.getHibernateSession();
		//-----------
		//接入方式
		String inway = "db";
		//配置id
		String in_db_config_id="";
		if((String) formDatas.get("sdiId")!=null&&(String) formDatas.get("sdiId")!=""){
			in_db_config_id=(String) formDatas.get("sdiId");
		}
		//配置名称
		String in_db_config_name="";
		if((String) formDatas.get("in_db_config_name")!=null&&(String) formDatas.get("in_db_config_name")!=""){
			in_db_config_name=(String) formDatas.get("in_db_config_name");
		}
		//资料集id
		String dataclassid="";
		HashMap<String,Object> targetMap = new HashMap<String,Object>();
		if((String) formDatas.get("dataclassid")!=null&&(String) formDatas.get("dataclassid")!=""){
			dataclassid=(String) formDatas.get("dataclassid");
			//通过资料集id查询目标表表名
			HashMap<String, Object> dataMap = new HashMap<String, Object>();
			dataMap.put("dataclassid", dataclassid);
			targetMap = (HashMap<String, Object>) session.createDySQLQuery("ClassConfig.selectTargetName",dataMap).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
		}
		//目标表连接id
		String target_connect_id = targetMap.get("connection_id").toString();
		//目标表表名
		String target_table_name = targetMap.get("dataclassid").toString();
		
		//资料集名称
		String dataclassname="";
		if((String) formDatas.get("dataclassname")!=null&&(String) formDatas.get("dataclassname")!=""){
			dataclassname=(String) formDatas.get("dataclassname");
		}
		//源数据库连接id
		String source_connect_id="";
		if((String) formDatas.get("source_connect_id")!=null&&(String) formDatas.get("source_connect_id")!=""){
			source_connect_id=(String) formDatas.get("source_connect_id");
		}
		//源数据库表名
		String source_table_name="";
		if((String) formDatas.get("source_table_name")!=null&&(String) formDatas.get("source_table_name")!=""){
			source_table_name=(String) formDatas.get("source_table_name");
		}
		
		//增量方式
		String incremental="";
		if((String) formDatas.get("incremental")!=null&&(String) formDatas.get("incremental")!=""){
			incremental=(String) formDatas.get("incremental");
		}
		//增量字段类型
		String incremental_type="";
		if((String) formDatas.get("incremental_type")!=null&&(String) formDatas.get("incremental_type")!=""){
			incremental_type=(String) formDatas.get("incremental_type");
		}
		//增量字段
		String incremental_field="";
		if((String) formDatas.get("incremental_field")!=null&&(String) formDatas.get("incremental_field")!=""){
			incremental_field=(String) formDatas.get("incremental_field");
		}
		//重复策略->主键标识
		String repetition_strategy="";
		if((String) formDatas.get("repetition_strategy")!=null&&(String) formDatas.get("repetition_strategy")!=""){
			repetition_strategy=(String) formDatas.get("repetition_strategy");
		}
		//接入文件
		String is_contain_file="";
		if((String) formDatas.get("is_contain_file")!=null&&(String) formDatas.get("is_contain_file")!=""){
			is_contain_file=(String) formDatas.get("is_contain_file");
		}
		//文件路径字段->是否启用宽表模式
		String file_fileds="";
		if((String) formDatas.get("file_fileds")!=null&&(String) formDatas.get("file_fileds")!=""){
			file_fileds=(String) formDatas.get("file_fileds");
		}
		//用戶名
		String username="";
		if((String) formDatas.get("username")!=null&&(String) formDatas.get("username")!=""){
			username=(String) formDatas.get("username");
		}
		//密碼
		String passwd="";
		if((String) formDatas.get("passwd")!=null&&(String) formDatas.get("passwd")!=""){
			passwd=(String) formDatas.get("passwd");
		}
		//是否解析
		String is_analysis="";
		if((String) formDatas.get("is_analysis")!=null&&(String) formDatas.get("is_analysis")!=""){
			is_analysis=(String) formDatas.get("is_analysis");
		}
		//备注
		String memo="";
		if((String) formDatas.get("descr")!=null&&(String) formDatas.get("descr")!=""){
			memo=(String) formDatas.get("descr");
		}
		//------------------
		//---add d 2018-11-05
		//sql语句
		String sql_text = "";
		if((String) formDatas.get("sql_text")!=null&&(String) formDatas.get("sql_text")!=""){
			sql_text=(String) formDatas.get("sql_text");
		}
		//类型
		String di_type = "";
		if((String) formDatas.get("di_type")!=null&&(String) formDatas.get("di_type")!=""){
			di_type=(String) formDatas.get("di_type");
		}
		
		
		//String create_user_id = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String create_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		//改造task_id。---2018-11-27
		String task_id = "";
		if((String) formDatas.get("task_id")!=null&&(String) formDatas.get("task_id")!=""){
			task_id=(String) formDatas.get("task_id");
		}else{
			task_id = UUID.randomUUID().toString();
		}
		String insert_in_db_config="INSERT INTO in_db_config(in_db_config_id,in_db_config_name,target_connect_id,"
				+ "target_table_name ,dataclassid,dataclassname,source_connect_id,source_table_name,incremental,incremental_type,"
				+ "incremental_field,is_contain_file,is_analysis,file_fileds,username,passwd,repetition_strategy,created_user_name,"
				+ "descr,sql_text,di_type,creation_date ) VALUES ('"+in_db_config_id+"','"+in_db_config_name+"','"+target_connect_id+"','"+target_table_name+
				"','"+dataclassid+"','"+dataclassname+"','"+source_connect_id+"','"+source_table_name+"','"+incremental+
				"','"+incremental_type+"','"+incremental_field+"','"+is_contain_file+"','"+is_analysis+"','"+file_fileds+
				"','"+username+"','"+passwd+"','"+repetition_strategy+"','"+create_user_name+"','"+memo+"','"+sql_text+"','"
				+di_type+"',now())";
		String insert_in_task_config="INSERT INTO task_config(task_config_id,in_config_id,inway,dataclassid,dataclassname,creation_date"
				+ ") VALUES('"+task_id+"','"+in_db_config_id+"','"+inway+"','"+dataclassid+"','"+dataclassname+"',now())";
		
		
		
		//---------------------------------------新增字段映射
		
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//开始事务
		session.beginTransaction();
		logger.info("HKDI-开始新增结构化采集表数据");
		try {
			session.createSQLQuery(insert_in_db_config).executeUpdate();
			logger.info("HKDI-数据写入表in_db_config成功！");
			session.createSQLQuery(insert_in_task_config).executeUpdate();
			logger.info("HKDI-数据写入表task_config成功！");
			//SaveMonitorInfo.saveMonitorBase(configid,dataclassid, session);//保存监控基本信息
			//增量规则入库到增量规则表
			if("Y".equals(incremental)){
					try {
						String type = "";
						String ruleMax = "";
						if("DATE".equals(incremental_type.toUpperCase())||"TIMESTAMP".equals(incremental_type.toUpperCase())||
							"DATETIE".equals(incremental_type.toUpperCase())||"SMALLDATETIME".equals(incremental_type.toUpperCase())||
							"DATETIME2".equals(incremental_type.toUpperCase())||"TIME".equals(incremental_type.toUpperCase())){//若是时间类型
							type = "DATE";
							//ruleMax="1900-01-01 00:00:00";
						}else if("NUMBER".equals(incremental_type.toUpperCase())||"FLOAT".equals(incremental_type.toUpperCase())||
							"INT".equals(incremental_type.toUpperCase())||"SMALLINT".equals(incremental_type.toUpperCase())||
							"REAL".equals(incremental_type.toUpperCase())||"INTEGER".equals(incremental_type.toUpperCase())||
							"BIGINT".equals(incremental_type.toUpperCase())){//若是数字类型
							type = "NUMBER";
							//ruleMax="0";
						}
						String in_incremental_rule_info_id = UUID.randomUUID().toString().replaceAll("-", "").substring(0,32);
						//增量规则表
						String insert_in_db_incremental_rule="INSERT INTO  in_db_incremental_rule(in_incremental_rule_info_id,in_db_config_id,"
							+ "source_field,source_field_maxvalue,source_field_type,source_field_maxvalue_previous"
							+ ") VALUES ('"+in_incremental_rule_info_id+"','"+in_db_config_id+"','"+incremental_field
							+"','"+ruleMax+"','"+type+"','"+ruleMax+"')";
						//增量规则流水表
						String in_db_incremental_rule_info ="INSERT INTO  in_db_incremental_rule_info(in_incremental_rule_info_id,in_db_config_id,source_field,"
								+ "source_field_maxvalue,source_field_type,source_field_maxvalue_previous) VALUES ('"
								+in_incremental_rule_info_id+"','"+in_db_config_id+"','"+incremental_field
								+"','"+ruleMax+"','"+type+"','"+ruleMax+"')";
						session.createSQLQuery(insert_in_db_incremental_rule).executeUpdate();
						logger.info("HKDI-数据写入表in_db_incremental_rule成功！");
						session.createSQLQuery(in_db_incremental_rule_info).executeUpdate();
						logger.info("HKDI-数据写入表in_db_incremental_rule_info成功！");
					} catch (Exception e) {
						throw new Exception(e.getMessage());
					}
			}
			//-----------
			addmappings(gridDatas, session,in_db_config_id);
			logger.info("HKDI-数据写入表in_config_fieldmapping成功！");
			session.commit();
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "保存成功！");
		} catch (Exception e) {
			logger.error("HKDI-数据写入出错！回滚。。。");
			session.rollback();
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败！"+e.getMessage());
			return retMsg;
		}finally{
			//session.close();
		}
		
		return retMsg;
	}
	
	@WebRemote
	public Map<String, Object> updateSDIConfig(HashMap<String, Object> map) throws Exception{
		//得到当前时间
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		String currdate =sdf.format(new Date(System.currentTimeMillis()));
		//表单中的数据：
		HashMap<String,Object> formDatas = (HashMap<String, Object>) map.get("formData");
		//表格中的数据：
		ArrayList gridDatas = (ArrayList) map.get("gridData");
		
		DBSession session=DataBaseUtil.getHibernateSession();
		//-----------
		//接入方式
		String inway = "db";
		//配置id
		String in_db_config_id="";
		if((String) formDatas.get("sdiId")!=null&&(String) formDatas.get("sdiId")!=""){
			in_db_config_id=(String) formDatas.get("sdiId");
		}
		//配置名称
		String in_db_config_name="";
		if((String) formDatas.get("in_db_config_name")!=null&&(String) formDatas.get("in_db_config_name")!=""){
			in_db_config_name=(String) formDatas.get("in_db_config_name");
		}
		//资料集id
		String dataclassid="";
		HashMap<String,Object> targetMap = new HashMap<String,Object>();
		if((String) formDatas.get("dataclassid")!=null&&(String) formDatas.get("dataclassid")!=""){
			dataclassid=(String) formDatas.get("dataclassid");
			//通过资料集id查询目标表表名
			HashMap<String, Object> dataMap = new HashMap<String, Object>();
			dataMap.put("dataclassid", dataclassid);
			targetMap = (HashMap<String, Object>) session.createDySQLQuery("ClassConfig.selectTargetName",dataMap).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
		}
		//目标表连接id
		String target_connect_id = targetMap.get("connection_id").toString();
		//目标表表名
		String target_table_name = targetMap.get("dataclassid").toString();
		//资料集名称
		String dataclassname="";
		if((String) formDatas.get("dataclassname")!=null&&(String) formDatas.get("dataclassname")!=""){
			dataclassname=(String) formDatas.get("dataclassname");
		}
		//源数据库连接id
		String source_connect_id="";
		if((String) formDatas.get("source_connect_id")!=null&&(String) formDatas.get("source_connect_id")!=""){
			source_connect_id=(String) formDatas.get("source_connect_id");
		}
		//源数据库表名
		String source_table_name="";
		if((String) formDatas.get("source_table_name")!=null&&(String) formDatas.get("source_table_name")!=""){
			source_table_name=(String) formDatas.get("source_table_name");
		}
		//增量方式
		String incremental="";
		if((String) formDatas.get("incremental")!=null&&(String) formDatas.get("incremental")!=""){
			incremental=(String) formDatas.get("incremental");
		}
		//增量字段类型
		String incremental_type="";
		if((String) formDatas.get("incremental_type")!=null&&(String) formDatas.get("incremental_type")!=""){
			incremental_type=(String) formDatas.get("incremental_type");
		}
		//增量字段
		String incremental_field="";
		if((String) formDatas.get("incremental_field")!=null&&(String) formDatas.get("incremental_field")!=""){
			incremental_field=(String) formDatas.get("incremental_field");
		}
		//重复策略
		String repetition_strategy="";
		if((String) formDatas.get("repetition_strategy")!=null&&(String) formDatas.get("repetition_strategy")!=""){
			repetition_strategy=(String) formDatas.get("repetition_strategy");
		}
		//接入文件
		String is_contain_file="";
		if((String) formDatas.get("is_contain_file")!=null&&(String) formDatas.get("is_contain_file")!=""){
			is_contain_file=(String) formDatas.get("is_contain_file");
		}
		//文件路径字段
		String file_fileds="";
		if((String) formDatas.get("file_fileds")!=null&&(String) formDatas.get("file_fileds")!=""){
			file_fileds=(String) formDatas.get("file_fileds");
		}
		//用戶名
		String username="";
		if((String) formDatas.get("username")!=null&&(String) formDatas.get("username")!=""){
			username=(String) formDatas.get("username");
		}
		//密碼
		String passwd="";
		if((String) formDatas.get("passwd")!=null&&(String) formDatas.get("passwd")!=""){
			passwd=(String) formDatas.get("passwd");
		}
		//是否解析
		String is_analysis="";
		if((String) formDatas.get("is_analysis")!=null&&(String) formDatas.get("is_analysis")!=""){
			is_analysis=(String) formDatas.get("is_analysis");
		}
		//备注
		String memo="";
		if((String) formDatas.get("descr")!=null&&(String) formDatas.get("descr")!=""){
			memo=(String) formDatas.get("descr");
		}
		
		//------------------
		//---add d 2018-11-05
		//sql语句
		String sql_text = "";
		if((String) formDatas.get("sql_text")!=null&&(String) formDatas.get("sql_text")!=""){
			sql_text=(String) formDatas.get("sql_text");
			sql_text = sql_text.replaceAll("'", "''");
		}
		//类型
		String di_type = "";
		if((String) formDatas.get("di_type")!=null&&(String) formDatas.get("di_type")!=""){
			di_type=(String) formDatas.get("di_type");
		}
		//String create_user_id = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String create_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		String task_id = UUID.randomUUID().toString();
		String update_in_db_config="update in_db_config set "
				+ "in_db_config_name='"+in_db_config_name+"',"
				+ "target_connect_id='"+target_connect_id+ "',"
				+ "target_table_name='"+target_table_name+ "',"
				+ "source_connect_id='"+source_connect_id+"',"
				+ "source_table_name='"+source_table_name+"',"
				+ "incremental='"+incremental+ "',"
				+ "incremental_type='"+incremental_type+ "',"
				+ "incremental_field='"+incremental_field+ "',"
				+ "is_contain_file='"+is_contain_file+ "',"
				+ "is_analysis='"+is_analysis+ "',"
				+ "file_fileds='"+file_fileds+ "',"
				+ "username='"+username+ "',"
				+ "passwd='"+passwd+ "',"
				+ "repetition_strategy='"+repetition_strategy+ "',"
				//+ "created_user_name='"+create_user_name+ "',"
				+ "last_updated_date='"+currdate+ "',"
				+ "descr='"+memo+ "',"
				+ "sql_text= '"+sql_text+"',"
				+ "di_type= '"+di_type+"' "
				+ "where in_db_config_id= '"+in_db_config_id+ "'";
				
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//开始事务
		session.beginTransaction();
		logger.info("HKDI-开始修改结构化采集表数据");
		try {
			session.createSQLQuery(update_in_db_config).executeUpdate();
			logger.info("HKDI-数据写入表in_db_config成功！");
			
			//增量规则入库到增量规则表
			if("Y".equals(incremental)){
				try {
					String del_in_db_incremental_rule = "delete from in_db_incremental_rule "+
							" where in_db_config_id= '"+in_db_config_id + "'";
					session.createSQLQuery(del_in_db_incremental_rule).executeUpdate();
					
					
					String type = "";
					String ruleMax = "";
					if("DATE".equals(incremental_type.toUpperCase())||"TIMESTAMP".equals(incremental_type.toUpperCase())||
						"DATETIE".equals(incremental_type.toUpperCase())||"SMALLDATETIME".equals(incremental_type.toUpperCase())||
						"DATETIME2".equals(incremental_type.toUpperCase())||"TIME".equals(incremental_type.toUpperCase())){//若是时间类型
						type = "DATE";
						//ruleMax="1900-01-01 00:00:00";
					}else if("NUMBER".equals(incremental_type.toUpperCase())||"FLOAT".equals(incremental_type.toUpperCase())||
						"INT".equals(incremental_type.toUpperCase())||"SMALLINT".equals(incremental_type.toUpperCase())||
						"REAL".equals(incremental_type.toUpperCase())||"INTEGER".equals(incremental_type.toUpperCase())||
						"BIGINT".equals(incremental_type.toUpperCase())){//若是数字类型
						type = "NUMBER";
						//ruleMax="0";
					}
					String in_incremental_rule_info_id = UUID.randomUUID().toString().replaceAll("-", "").substring(0,32);
					//增量规则表
					String insert_in_db_incremental_rule="INSERT INTO  in_db_incremental_rule(in_incremental_rule_info_id,in_db_config_id,"
						+ "source_field,source_field_maxvalue,source_field_type,source_field_maxvalue_previous"
						+ ") VALUES ('"+in_incremental_rule_info_id+"','"+in_db_config_id+"','"+incremental_field
						+"','"+ruleMax+"','"+type+"','"+ruleMax+"')";
					//增量规则流水表
					String in_db_incremental_rule_info ="INSERT INTO  in_db_incremental_rule_info(in_incremental_rule_info_id,in_db_config_id,source_field,"
							+ "source_field_maxvalue,source_field_type,source_field_maxvalue_previous) VALUES ('"
							+in_incremental_rule_info_id+"','"+in_db_config_id+"','"+incremental_field
							+"','"+ruleMax+"','"+type+"','"+ruleMax+"')";
					session.createSQLQuery(insert_in_db_incremental_rule).executeUpdate();
					logger.info("HKDI-数据写入表in_db_incremental_rule成功！");
					session.createSQLQuery(in_db_incremental_rule_info).executeUpdate();
					logger.info("HKDI-数据写入表in_db_incremental_rule_info成功！");
				} catch (Exception e) {
					throw new Exception(e.getMessage());
				}
			}
			//-----------
			HashMap<String, Object> mapMgr = new HashMap<String, Object>();
			mapMgr.put("config_id", in_db_config_id);
			deletemappings(mapMgr,session);
			//用新的ID
			ArrayList gridDatasNew = (ArrayList)gridDatas.clone();
			for (int i = 0; i < gridDatasNew.size(); i++) {
				((HashMap)gridDatasNew.get(i)).put("in_config_fieldmapping_id",UUID.randomUUID().toString().replaceAll("-", "").substring(0,32));
			}
			addmappings(gridDatasNew, session,in_db_config_id);
			logger.info("HKDI-数据写入表in_config_fieldmapping成功！");
			session.commit();
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "保存成功！");
		} catch (Exception e) {
			logger.error("HKDI-数据写入出错！回滚。。。");
			session.rollback();
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败！"+e.getMessage());
			return retMsg;
		}finally{
			session.close();
		}
		return retMsg;
	}
	
	@WebRemote
	public Map<String, Object> delSDIConfig(HashMap<String, Object> map) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//配置id
		String config_id="";
		if((String) map.get("in_config_id")!=null&&(String) map.get("in_config_id")!=""){
			config_id=(String) map.get("in_config_id");
		}
		//判断是否绑定有处理任务；有，不能删，需先删除配置任务。
		HashMap<String, Object> dataMap = new HashMap<String, Object>();
		dataMap.put("config_id", config_id);
		HashMap<String, Object> targetMap = null;
		targetMap = (HashMap<String, Object>) session.createDySQLQuery("SDIConfigMgrSql.taskByConfigId",dataMap).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
		if(targetMap.isEmpty()){
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "删除失败，主任务不存在！");
			return retMsg;
		}else {
			if(targetMap.get("dh_config_id")!=null&&!"".equals(targetMap.get("dh_config_id"))){
				retMsg.put("retcode", ReturnMsg.FAIL_CODE);
				retMsg.put("retmsg", "删除失败，绑定有处理任务！");
				return retMsg;
			}
		}
		
		//判断是否绑定了定时任务，若绑定了则不能删除
		HashMap<String, Object> targetMap2 = null;
		targetMap2 = (HashMap<String, Object>) session.createDySQLQuery("SDIConfigMgrSql.ishassch",dataMap).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询是否绑定了定时任务
		System.out.println("config_id="+config_id);
		System.out.println("targetMap2="+targetMap2);
		if(!targetMap2.get("tcount").toString().equals("0")){//若绑定了定时任务
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "删除失败，该任务已绑定定时任务，需首先删除绑定的定时任务！");
			return retMsg;
		}
		try {
			//开始事务
			session.beginTransaction();
			//删除配置映射通过config_id
			String del_mappping = "delete from in_config_fieldmapping where (in_db_config_id='"+config_id+"')";
			//删除增量规则表config_id
			String del_incremental_rule = "delete from in_db_incremental_rule where (in_db_config_id='"+config_id+"')";
			//删除增量规则表流水表config_id
			String del_incremental_rule_info = "delete from in_db_incremental_rule_info where (in_db_config_id='"+config_id+"')";
			//删除配置任务
			String db_config = "delete from in_db_config where (in_db_config_id='"+config_id+"')";
			//删除任务
			String task_config = "delete from task_config where (in_config_id='"+config_id+"')";
			
			session.createSQLQuery(del_mappping).executeUpdate();
			session.createSQLQuery(del_incremental_rule).executeUpdate();
			session.createSQLQuery(del_incremental_rule_info).executeUpdate();
			session.createSQLQuery(db_config).executeUpdate();
			session.createSQLQuery(task_config).executeUpdate();
			session.commit();
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "删除成功！");
		} catch (Exception e) {
			session.rollback();
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "删除失败！"+e.getMessage());
			return retMsg;
		}finally{
			session.close();
		}
		
		return retMsg;
	}
	
	public void addmappings(ArrayList list,DBSession session,String in_db_config_id) throws Exception{
		for(int a=0;a<list.size();a++){
			HashMap map=(HashMap) list.get(a);
			String mappingid=(String) map.get("in_config_fieldmapping_id");
			//System.out.println(mappingid);
			//源字段英文名
			String sourfield=(String) map.get("source_field");
			//源字段中文名
			String sourfieldname=(String) map.get("source_field_name");
			//源字段类型
			String sourtype=(String) map.get("source_field_type");
			//源字段数据长度
			Double sourlength=Double.parseDouble(map.get("source_field_length").toString());
			
			//目的字段英文名
			String field="";
			if((String) map.get("target_field")!="" && (String) map.get("target_field")!=null){
				field=(String) map.get("target_field");
			}
			//目的字段中文名
			String fieldname="";
			if((String) map.get("target_field_name")!="" && (String) map.get("target_field_name")!=null){
				fieldname=(String) map.get("target_field_name");
			}
			//目的字段类型
			String type="";
			if((String) map.get("target_field_type")!="" && (String) map.get("target_field_type")!=null){
				type=(String) map.get("target_field_type");
			}
			//目的字段数据长度
			Object length=0.0;
			if((Object) map.get("target_field_length")!=null && (Object) map.get("target_field_length")!=""){
				length=(Object) map.get("target_field_length");
			}
			//任务id
			String intaskid=in_db_config_id;
		
			String sql = "insert into in_config_fieldmapping(in_config_fieldmapping_id,in_db_config_id,"
					+ "source_field,target_field,source_field_name,target_field_name,"
					+ "source_field_type,source_field_length,target_field_type,target_field_length"
					+") values('"+mappingid+"','"+intaskid+"','"+sourfield+"','"+field+
					"','"+sourfieldname+"','"+fieldname+"','"+sourtype+"','"+sourlength+"','"
					+type+"','"+length+"')";
			
			session.createSQLQuery(sql).executeUpdate();
		}
	}
	
	public void deletemappings(HashMap map,DBSession session){
			
		//任务id ，将任务下的字段映射数据删除
		String config_id="";
		if((String) map.get("config_id")!=null&&(String) map.get("config_id")!=""){
			config_id=(String) map.get("config_id");
		}
		
		String delete_in_config_fieldmapping = "delete from in_config_fieldmapping where in_db_config_id ='"+config_id+"'";
			session.createSQLQuery(delete_in_config_fieldmapping).executeUpdate();
	}
}
