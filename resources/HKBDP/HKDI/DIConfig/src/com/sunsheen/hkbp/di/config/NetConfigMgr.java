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

@Name("com.sunsheen.hkbp.di.config.NetConfigMgr")
public class NetConfigMgr {
	
	@WebRemote
	public static Map<String, Object> insertnet(HashMap map){
		DBSession session=DataBaseUtil.getHibernateSession();

		//接入模式
		String inway="net";
		
		//配置id
		String config_id="";
		if((String) map.get("uuid")!=null&&(String) map.get("uuid")!=""){
			config_id=(String) map.get("uuid");
		}
		//资料集id
		String net_datasetid="";
		HashMap<String,Object> targetMap = new HashMap<String,Object>();
		if((String) map.get("net_datasetid")!=null&&(String) map.get("net_datasetid")!=""){
			net_datasetid=(String) map.get("net_datasetid");
			//通过资料集id查询目标表表名
			HashMap<String, Object> dataMap = new HashMap<String, Object>();
			dataMap.put("dataclassid", net_datasetid);
			targetMap = (HashMap<String, Object>) session.createDySQLQuery("ClassConfig.selectTargetName",dataMap).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
		}
		
		//目标表连接id
		String net_target_connect_id = targetMap.get("connection_id").toString();
				
		//目标表表名
		String net_target_table_name = targetMap.get("dataclassid").toString();
		
		//资料集名称
		String net_dataclassname="";
		if((String) map.get("net_dataclassname")!=null&&(String) map.get("net_dataclassname")!=""){
			net_dataclassname=(String) map.get("net_dataclassname");
		}

		//服务器地址
		String net_server_ip="";
		if((String) map.get("net_server_ip")!=null&&(String) map.get("net_server_ip")!=""){
			net_server_ip=(String) map.get("net_server_ip");
		}
		
		//用户名
		String net_username="";
		if((String) map.get("net_username")!=null&&(String) map.get("net_username")!=""){
			net_username=(String) map.get("net_username");
		}
		
		//密码
		String net_passwd="";
		if((String) map.get("net_passwd")!=null&&(String) map.get("net_passwd")!=""){
			net_passwd=(String) map.get("net_passwd");
		}
		
		//有效文件名格式
		String net_filename_rule="";
		if((String) map.get("net_filename_rule")!=null&&(String) map.get("net_filename_rule")!=""){
			net_filename_rule=(String) map.get("net_filename_rule");
		}
		
		//目录
		String net_file_path="";
		if((String) map.get("net_file_path")!=null&&(String) map.get("net_file_path")!=""){
			net_file_path=(String) map.get("net_file_path");
		}
		
		//包含子目录
		String net_is_contain_sub_directory="";
		if((String) map.get("net_is_contain_sub_directory")!=null&&(String) map.get("net_is_contain_sub_directory")!=""){
			net_is_contain_sub_directory=(String) map.get("net_is_contain_sub_directory");
		}
		
		
		//子目录文件名格式
		String net_sub_directory_filename_rule="";
		if((String) map.get("net_sub_directory_filename_rule")!=null&&(String) map.get("net_sub_directory_filename_rule")!=""){
			net_sub_directory_filename_rule=(String) map.get("net_sub_directory_filename_rule");
		}
		
		//增量读取
		String net_incremental="";
		if((String) map.get("net_incremental")!=null&&(String) map.get("net_incremental")!=""){
			net_incremental=(String) map.get("net_incremental");
		}
		
		//删除原路径文件
		String net_is_del="";
		if((String) map.get("net_is_del")!=null&&(String) map.get("net_is_del")!=""){
			net_is_del=(String) map.get("net_is_del");
		}
		
		//是否解析
		String net_is_analysis = "";
		if((String) map.get("net_is_analysis")!=null&&(String) map.get("net_is_analysis")!=""){
			net_is_del=(String) map.get("net_is_analysis");
		}
				
		//备注
		String net_descr="";
		if((String) map.get("net_descr")!=null&&(String) map.get("net_descr")!=""){
			net_descr=(String) map.get("net_descr");
		}
		
		//配置名称
		String in_file_config_name="";
		if((String) map.get("net_in_file_config_name")!=null&&(String) map.get("net_in_file_config_name")!=""){
			in_file_config_name=(String) map.get("net_in_file_config_name");
		}
		//String create_user_id = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String create_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		String task_id = UUID.randomUUID().toString();
		
		String insert_in_net_config="INSERT INTO in_file_config(in_file_config_id,in_file_config_name,inway,"
				+ "username,passwd,server_ip,file_path,target_connect_id,target_table_name,dataclassid,dataclassname,"
				+ "filename_rule,is_contain_sub_directory,sub_directory_filename_rule,incremental,"
				+ "is_del,is_analysis,created_user_name,descr) VALUES ('"
				+config_id+"','"+in_file_config_name+"','"+inway+"','"+net_username+"','"+net_passwd+"','"+net_server_ip+"','"
				+net_file_path+"','"+net_target_connect_id+"','"+net_target_table_name+"','"+net_datasetid+"','"+net_dataclassname+"','"
				+net_filename_rule+"','"+net_is_contain_sub_directory+"','"+net_sub_directory_filename_rule+"','"+net_incremental+"','"+net_is_del+"','"
				+net_is_analysis+"','"+create_user_name+"','"+net_descr+"')";
		System.out.println(insert_in_net_config);
		
		
		String insert_in_task_config="INSERT INTO task_config(task_config_id,in_config_id,inway,dataclassid,dataclassname"
				+ ") VALUES('"+task_id+"','"+config_id+"','"+inway+"','"+net_datasetid+"','"+net_dataclassname+"')";
		
		
		Map<String, Object> retMsg = new HashMap<String, Object>();
		try {
			session.createSQLQuery(insert_in_net_config).executeUpdate();
			session.createSQLQuery(insert_in_task_config).executeUpdate();
			//SaveMonitorInfo.saveMonitorBase(configid,dataclassid, session);//保存监控基本信息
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
	public static Map<String, Object> updateftp(HashMap map){
		DBSession session=DataBaseUtil.getHibernateSession();
		//得到当前时间
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		String currdate =sdf.format(new Date(System.currentTimeMillis()));
		//配置id
		String config_id="";
		if((String) map.get("config_id")!=null&&(String) map.get("config_id")!=""){
			config_id=(String) map.get("config_id");
		}
		//资料集id
		String net_datasetid="";
		HashMap<String,Object> targetMap = new HashMap<String,Object>();
		if((String) map.get("net_datasetid")!=null&&(String) map.get("net_datasetid")!=""){
			net_datasetid=(String) map.get("net_datasetid");
			//通过资料集id查询目标表表名
			HashMap<String, Object> dataMap = new HashMap<String, Object>();
			dataMap.put("dataclassid", net_datasetid);
			targetMap = (HashMap<String, Object>) session.createDySQLQuery("ClassConfig.selectTargetName",dataMap).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
		}
		//目标表连接id
		String net_target_connect_id = targetMap.get("connection_id").toString();			
		//目标表表名
		String net_target_table_name = targetMap.get("dataclassid").toString();
		//资料集名称
		String net_dataclassname="";
		if((String) map.get("net_dataclassname")!=null&&(String) map.get("net_dataclassname")!=""){
			net_dataclassname=(String) map.get("net_dataclassname");
		}
		//服务器地址
		String net_server_ip="";
		if((String) map.get("net_server_ip")!=null&&(String) map.get("net_server_ip")!=""){
			net_server_ip=(String) map.get("net_server_ip");
		}
		//用户名
		String net_username="";
		if((String) map.get("net_username")!=null&&(String) map.get("net_username")!=""){
			net_username=(String) map.get("net_username");
		}
		//密码
		String net_passwd="";
		if((String) map.get("net_passwd")!=null&&(String) map.get("net_passwd")!=""){
			net_passwd=(String) map.get("net_passwd");
		}
		//有效文件名格式
		String net_filename_rule="";
		if((String) map.get("net_filename_rule")!=null&&(String) map.get("net_filename_rule")!=""){
			net_filename_rule=(String) map.get("net_filename_rule");
		}
		//目录
		String net_file_path="";
		if((String) map.get("net_file_path")!=null&&(String) map.get("net_file_path")!=""){
			net_file_path=(String) map.get("net_file_path");
		}
		//包含子目录
		String net_is_contain_sub_directory="";
		if((String) map.get("net_is_contain_sub_directory")!=null&&(String) map.get("net_is_contain_sub_directory")!=""){
			net_is_contain_sub_directory=(String) map.get("net_is_contain_sub_directory");
		}
		//子目录文件名格式
		String net_sub_directory_filename_rule="";
		if((String) map.get("net_sub_directory_filename_rule")!=null&&(String) map.get("net_sub_directory_filename_rule")!=""){
			net_sub_directory_filename_rule=(String) map.get("net_sub_directory_filename_rule");
		}
		//增量读取
		String net_incremental="";
		if((String) map.get("net_incremental")!=null&&(String) map.get("net_incremental")!=""){
			net_incremental=(String) map.get("net_incremental");
		}
		//删除原路径文件
		String net_is_del="";
		if((String) map.get("net_is_del")!=null&&(String) map.get("net_is_del")!=""){
			net_is_del=(String) map.get("net_is_del");
		}
		//是否解析
		String net_is_analysis = "";
		if((String) map.get("net_is_analysis")!=null&&(String) map.get("net_is_analysis")!=""){
			net_is_analysis=(String) map.get("net_is_analysis");
		}
		//备注
		String net_descr="";
		if((String) map.get("descr")!=null&&(String) map.get("descr")!=""){
			net_descr=(String) map.get("descr");
		}
		String create_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		String sql_in_net_config = "update in_file_config set "
		+ "username='"+net_username
		+ "',passwd='"+net_passwd
		+ "',server_ip='"+net_server_ip
		+ "',file_path='"+net_file_path
		+ "',target_connect_id='"+net_target_connect_id
		+ "',target_table_name='"+net_target_table_name
		+ "',filename_rule='"+net_filename_rule
		+ "',is_contain_sub_directory='"+net_is_contain_sub_directory
		+ "',sub_directory_filename_rule='"+net_sub_directory_filename_rule
		+ "',incremental='"+net_incremental
		+ "',is_del='"+net_is_del
		+ "',is_analysis='"+net_is_analysis
		+ "',created_user_name='"+create_user_name
		+ "',last_updated_date='"+currdate
		+ "',descr='"+net_descr
		+ "' where in_file_config_id= '"+config_id+ "'";
		Map<String, Object> retMsg = new HashMap<String, Object>();
		try {
			session.createSQLQuery(sql_in_net_config).executeUpdate();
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
	public static Map<String, Object> delnet(HashMap<String, Object> map) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//配置id
		String config_id="";
		if((String) map.get("in_config_id")!=null&&(String) map.get("in_config_id")!=""){
			config_id=(String) map.get("in_config_id");
		}
		try {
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
			//删除增量规则表流水表config_id
			String del_incremental_rule_info = "delete from in_file_incremental_rule_info where (in_file_config_id='"+config_id+"')";
			//删除配置任务
			String db_config = "delete from in_file_config where (in_file_config_id='"+config_id+"')";
			//删除任务
			String task_config = "delete from task_config where (in_config_id='"+config_id+"')";
			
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
