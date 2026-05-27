package com.sunsheen.hkbp.di.config;

import java.text.SimpleDateFormat;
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

@Name("com.sunsheen.hkbp.di.config.DBConfigMgr")
public class DBConfigMgr {
	
	@WebRemote
	public static Map<String, Object> insertdb(HashMap<String, Object> map) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		//接入方式
		String inway = "db";
		//配置id
		String config_id="";
		if((String) map.get("uuid")!=null&&(String) map.get("uuid")!=""){
			config_id=(String) map.get("uuid");
		}
		//配置名称
		String in_db_config_name="";
		if((String) map.get("in_db_config_name")!=null&&(String) map.get("in_db_config_name")!=""){
			in_db_config_name=(String) map.get("in_db_config_name");
		}
		//资料集id
		String dataclassid="";
		HashMap<String,Object> targetMap = new HashMap<String,Object>();
		if((String) map.get("datasetid")!=null&&(String) map.get("datasetid")!=""){
			dataclassid=(String) map.get("datasetid");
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
		if((String) map.get("dataclassname")!=null&&(String) map.get("dataclassname")!=""){
			dataclassname=(String) map.get("dataclassname");
		}
		//源数据库连接id
		String source_connect_id="";
		if((String) map.get("source_table_id")!=null&&(String) map.get("source_table_id")!=""){
			source_connect_id=(String) map.get("source_table_id");
		}
		//源数据库表名
		String source_table_name="";
		if((String) map.get("source_table_name")!=null&&(String) map.get("source_table_name")!=""){
			source_table_name=(String) map.get("source_table_name");
		}
		//增量方式
		String incremental="";
		if((String) map.get("incremental")!=null&&(String) map.get("incremental")!=""){
			incremental=(String) map.get("incremental");
		}
		//增量字段类型
		String incremental_type="";
		if((String) map.get("incremental_type")!=null&&(String) map.get("incremental_type")!=""){
			incremental_type=(String) map.get("incremental_type");
		}
		//增量字段
		String incremental_field="";
		if((String) map.get("incremental_field")!=null&&(String) map.get("incremental_field")!=""){
			incremental_field=(String) map.get("incremental_field");
		}
		//重复策略
		String repetition_strategy="";
		if((String) map.get("repetition_strategy")!=null&&(String) map.get("repetition_strategy")!=""){
			repetition_strategy=(String) map.get("repetition_strategy");
		}
		//接入文件
		String is_contain_file="";
		if((String) map.get("is_contain_file")!=null&&(String) map.get("is_contain_file")!=""){
			is_contain_file=(String) map.get("is_contain_file");
		}
		//文件路径字段
		String file_fileds="";
		if((String) map.get("file_fileds")!=null&&(String) map.get("file_fileds")!=""){
			file_fileds=(String) map.get("file_fileds");
		}
		//用戶名
		String username="";
		if((String) map.get("username")!=null&&(String) map.get("username")!=""){
			username=(String) map.get("username");
		}
		//密碼
		String passwd="";
		if((String) map.get("passwd")!=null&&(String) map.get("passwd")!=""){
			passwd=(String) map.get("passwd");
		}
		//是否解析
		String is_analysis="";
		if((String) map.get("is_analysis")!=null&&(String) map.get("is_analysis")!=""){
			is_analysis=(String) map.get("is_analysis");
		}
		//备注
		String memo="";
		if((String) map.get("descr")!=null&&(String) map.get("descr")!=""){
			memo=(String) map.get("descr");
		}
		//String create_user_id = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String create_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		String task_id = UUID.randomUUID().toString();
		String insert_in_db_config="INSERT INTO in_db_config(in_db_config_id,in_db_config_name,target_connect_id,"
				+ "target_table_name ,dataclassid,dataclassname,source_connect_id,source_table_name,incremental,incremental_type,"
				+ "incremental_field,is_contain_file,is_analysis,file_fileds,username,passwd,repetition_strategy,created_user_name,"
				+ "descr ) VALUES ('"+config_id+"','"+in_db_config_name+"','"+target_connect_id+"','"+target_table_name+
				"','"+dataclassid+"','"+dataclassname+"','"+source_connect_id+"','"+source_table_name+"','"+incremental+
				"','"+incremental_type+"','"+incremental_field+"','"+is_contain_file+"','"+is_analysis+"','"+file_fileds+
				"','"+username+"','"+passwd+"','"+repetition_strategy+"','"+create_user_name+"','"+memo+"')";
		String insert_in_task_config="INSERT INTO task_config(task_config_id,in_config_id,inway,dataclassid,dataclassname"
				+ ") VALUES('"+task_id+"','"+config_id+"','"+inway+"','"+dataclassid+"','"+dataclassname+"')";
		Map<String, Object> retMsg = new HashMap<String, Object>();
		try {
			session.createSQLQuery(insert_in_db_config).executeUpdate();
			session.createSQLQuery(insert_in_task_config).executeUpdate();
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
							ruleMax="1987-01-01 02:58:00";
						}else if("NUMBER".equals(incremental_type.toUpperCase())||"FLOAT".equals(incremental_type.toUpperCase())||
							"INT".equals(incremental_type.toUpperCase())||"SMALLINT".equals(incremental_type.toUpperCase())||
							"REAL".equals(incremental_type.toUpperCase())||"INTEGER".equals(incremental_type.toUpperCase())||
							"BIGINT".equals(incremental_type.toUpperCase())){//若是数字类型
							type = "NUMBER";
							ruleMax="0";
						}
						String in_incremental_rule_info_id = UUID.randomUUID().toString();
						//增量规则表
						String insert_in_db_incremental_rule="INSERT INTO  in_db_incremental_rule(in_incremental_rule_info_id,in_db_config_id,"
							+ "source_field,source_field_maxvalue,source_field_type,source_field_maxvalue_previous"
							+ ") VALUES ('"+in_incremental_rule_info_id+"','"+config_id+"','"+incremental_field
							+"','"+ruleMax+"','"+type+"','"+ruleMax+"')";
						//增量规则流水表
						String in_db_incremental_rule_info ="INSERT INTO  in_db_incremental_rule_info(in_incremental_rule_info_id,in_db_config_id,source_field,"
								+ "source_field_maxvalue,source_field_type,source_field_maxvalue_previous) VALUES ('"
								+in_incremental_rule_info_id+"','"+config_id+"','"+incremental_field
								+"','"+ruleMax+"','"+type+"','"+ruleMax+"')";
						session.createSQLQuery(insert_in_db_incremental_rule).executeUpdate();
						session.createSQLQuery(in_db_incremental_rule_info).executeUpdate();
					} catch (Exception e) {
						throw new Exception(e.getMessage());
					}
			}
			session.commit();
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "保存成功！");
		} catch (Exception e) {
			session.rollback();
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败！"+e.getMessage());
		}
		session.close();
		return retMsg;
	}
	
	@WebRemote
	public static Map<String, Object> updatedb(HashMap<String, Object> map) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		//得到当前时间
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		String currdate =sdf.format(new Date(System.currentTimeMillis()));
		//配置id
		String config_id="";
		if((String) map.get("config_id")!=null&&(String) map.get("config_id")!=""){
			config_id=(String) map.get("config_id");
		}
		//配置名称
		String in_db_config_name="";
		if((String) map.get("in_db_config_name")!=null&&(String) map.get("in_db_config_name")!=""){
			in_db_config_name=(String) map.get("in_db_config_name");
		}
		//资料集id
		String dataclassid="";
		HashMap<String,Object> targetMap = new HashMap<String,Object>();
		if((String) map.get("datasetid")!=null&&(String) map.get("datasetid")!=""){
			dataclassid=(String) map.get("datasetid");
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
		if((String) map.get("dataclassname")!=null&&(String) map.get("dataclassname")!=""){
			dataclassname=(String) map.get("dataclassname");
		}
		//源数据库连接id
		String source_connect_id="";
		if((String) map.get("source_table_id")!=null&&(String) map.get("source_table_id")!=""){
			source_connect_id=(String) map.get("source_table_id");
		}
		//源数据库表名
		String source_table_name="";
		if((String) map.get("source_table_name")!=null&&(String) map.get("source_table_name")!=""){
			source_table_name=(String) map.get("source_table_name");
		}
		//增量方式
		String incremental="";
		if((String) map.get("incremental")!=null&&(String) map.get("incremental")!=""){
			incremental=(String) map.get("incremental");
		}
		//增量字段类型
		String incremental_type="";
		if((String) map.get("incremental_type")!=null&&(String) map.get("incremental_type")!=""){
			incremental_type=(String) map.get("incremental_type");
		}
		//增量字段
		String incremental_field="";
		if((String) map.get("incremental_field")!=null&&(String) map.get("incremental_field")!=""){
			incremental_field=(String) map.get("incremental_field");
		}
				//重复策略
		String repetition_strategy="";
		if((String) map.get("repetition_strategy")!=null&&(String) map.get("repetition_strategy")!=""){
			repetition_strategy=(String) map.get("repetition_strategy");
		}
		//接入文件
		String is_contain_file="";
		if((String) map.get("is_contain_file")!=null&&(String) map.get("is_contain_file")!=""){
			is_contain_file=(String) map.get("is_contain_file");
		}
		//文件路径字段
		String file_fileds="";
		if((String) map.get("file_fileds")!=null&&(String) map.get("file_fileds")!=""){
			file_fileds=(String) map.get("file_fileds");
		}
		//用戶名
		String username="";
		if((String) map.get("username")!=null&&(String) map.get("username")!=""){
			username=(String) map.get("username");
		}
		//密碼
		String passwd="";
		if((String) map.get("passwd")!=null&&(String) map.get("passwd")!=""){
			passwd=(String) map.get("passwd");
		}
		//是否解析
		String is_analysis="";
		if((String) map.get("is_analysis")!=null&&(String) map.get("is_analysis")!=""){
			is_analysis=(String) map.get("is_analysis");
		}
		//备注
		String memo="";
		if((String) map.get("descr")!=null&&(String) map.get("descr")!=""){
			memo=(String) map.get("descr");
		}
		String create_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		String sql_in_db_config = "update in_db_config set "
				+ "target_connect_id='"+target_connect_id+ "',"
				+ "target_table_name='"+target_table_name+ "',"
				+ "incremental='"+incremental+ "',"
				+ "incremental_type='"+incremental_type+ "',"
				+ "incremental_field='"+incremental_field+ "',"
				+ "is_contain_file='"+is_contain_file+ "',"
				+ "is_analysis='"+is_analysis+ "',"
				+ "file_fileds='"+file_fileds+ "',"
				+ "username='"+username+ "',"
				+ "passwd='"+passwd+ "',"
				+ "repetition_strategy='"+repetition_strategy+ "',"
				+ "created_user_name='"+create_user_name+ "',"
				+ "last_updated_date='"+currdate+ "',"
				+ "descr='"+memo+ "'"
				+ "where in_db_config_id= '"+config_id+ "'";
		Map<String, Object> retMsg = new HashMap<String, Object>();
		try {
			if("Y".equals(incremental)){
				String del_in_db_incremental_rule = "delete from in_db_incremental_rule "+
						" where in_db_config_id= '"+config_id + "'";
				try {
					session.createSQLQuery(del_in_db_incremental_rule).executeUpdate();
				} catch (Exception e) {
					throw new Exception("删除增量规则异常:"+e.getMessage());
				}
				try {
					String type = "";
					String ruleMax = "";
					if("DATE".equals(incremental_type.toUpperCase())||"TIMESTAMP".equals(incremental_type.toUpperCase())||
						"DATETIE".equals(incremental_type.toUpperCase())||"SMALLDATETIME".equals(incremental_type.toUpperCase())||
						"DATETIME2".equals(incremental_type.toUpperCase())||"TIME".equals(incremental_type.toUpperCase())){//若是时间类型
						type = "DATE";
						ruleMax="1987-01-01 02:58:00.0";
					}else if("NUMBER".equals(incremental_type.toUpperCase())||"FLOAT".equals(incremental_type.toUpperCase())||
						"INT".equals(incremental_type.toUpperCase())||"SMALLINT".equals(incremental_type.toUpperCase())||
						"REAL".equals(incremental_type.toUpperCase())||"INTEGER".equals(incremental_type.toUpperCase())||
						"BIGINT".equals(incremental_type.toUpperCase())){//若是数字类型
						type = "NUMBER";
						ruleMax="0";
					}
					String in_incremental_rule_info_id = UUID.randomUUID().toString();
					//增量规则表
					String insert_in_db_incremental_rule="INSERT INTO  in_db_incremental_rule(in_incremental_rule_info_id,in_db_config_id,"
						+ "source_field,source_field_maxvalue,source_field_type,source_field_maxvalue_previous"
						+ ") VALUES ('"+in_incremental_rule_info_id+"','"+config_id+"','"+incremental_field
						+"','"+ruleMax+"','"+type+"','"+ruleMax+"')";
					//增量规则流水表
					String in_db_incremental_rule_info ="INSERT INTO  in_db_incremental_rule_info(in_incremental_rule_info_id,in_db_config_id,source_field,"
							+ "source_field_maxvalue,source_field_type,source_field_maxvalue_previous) VALUES ('"
							+in_incremental_rule_info_id+"','"+config_id+"','"+incremental_field
							+"','"+ruleMax+"','"+type+"','"+ruleMax+"')";
					session.createSQLQuery(insert_in_db_incremental_rule).executeUpdate();
					session.createSQLQuery(in_db_incremental_rule_info).executeUpdate();
				} catch (Exception e) {
					throw new Exception(e.getMessage());
				}
						
			}
			session.createSQLQuery(sql_in_db_config).executeUpdate();
			session.commit();
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "保存成功！");
		} catch (Exception e) {
			session.rollback();
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败！"+e.getMessage());
		}
		session.close();
		return retMsg;
	}
	
	@WebRemote
	public static Map<String, Object> deldb(HashMap<String, Object> map) throws Exception{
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
		targetMap = (HashMap<String, Object>) session.createDySQLQuery("TaskMgr.taskByConfigId",dataMap).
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
		targetMap2 = (HashMap<String, Object>) session.createDySQLQuery("TaskMgr.ishassch",dataMap).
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
		}
		session.close();
		return retMsg;
	}
}
