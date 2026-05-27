package com.sunsheen.hkbdp.hkdi.unsdi;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.UUID;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;

public class FTPConfigMgr {
	
	public static void addFTPConfig(HashMap<String, Object> map,DBSession session,String inway) throws Exception{

		//配置id
		String in_file_config_id="";
		if((String) map.get("in_file_config_id")!=null&&(String) map.get("in_file_config_id")!=""){
			in_file_config_id=(String) map.get("in_file_config_id");
		}
		
		//获得路径并拆分
		String allPath = (String) map.get("source_path");
		
		
		String dataclassname = (String) map.get("store_path");
		
		//服务器地址
		String server_ip=allPath.substring(allPath.indexOf("//")+2, allPath.indexOf("/", allPath.indexOf("//")+2));
	
		//用户名
		String username="";
		if((String) map.get("username")!=null&&(String) map.get("username")!=""){
			username=(String) map.get("username");
		}
		
		//密码
		String passwd="";
		if((String) map.get("passwd")!=null&&(String) map.get("passwd")!=""){
			passwd=(String) map.get("passwd");
		}
		
		//有效文件名格式
		String filename_rule="";
		if((String) map.get("filename_rule")!=null&&(String) map.get("filename_rule")!=""){
			filename_rule=(String) map.get("filename_rule");
		}
		
		//目录
		String file_path = "";
		try{
			file_path=allPath.substring(allPath.indexOf("/", allPath.indexOf("//")+2)+1);
		}catch(Exception e){
			file_path = "/";
		}
	
		//包含子目录
		String is_contain_sub_directory="";
		if((String) map.get("is_contain_sub_directory")!=null&&(String) map.get("is_contain_sub_directory")!=""){
			is_contain_sub_directory=(String) map.get("is_contain_sub_directory");
		}
		
		
		//子目录文件名格式
		String sub_directory_filename_rule="";
		if((String) map.get("sub_directory_filename_rule")!=null&&(String) map.get("sub_directory_filename_rule")!=""){
			sub_directory_filename_rule=(String) map.get("sub_directory_filename_rule");
		}
		
		//增量读取
		String incremental="";
		if((String) map.get("incremental")!=null&&(String) map.get("incremental")!=""){
			incremental=(String) map.get("incremental");
		}
		
		//删除原路径文件
		String is_del="";
		if((String) map.get("is_del")!=null&&(String) map.get("is_del")!=""){
			is_del=(String) map.get("is_del");
		}
				
		//备注
		String descr="";
		if((String) map.get("descr")!=null&&(String) map.get("descr")!=""){
			descr=(String) map.get("descr");
		}
		
		//配置名称
		String in_file_config_name="";
		if((String) map.get("in_file_config_name")!=null&&(String) map.get("in_file_config_name")!=""){
			in_file_config_name=(String) map.get("in_file_config_name");
		}
		String create_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		String task_id = UUID.randomUUID().toString().replace("-", "").substring(0, 32);;
		
		String insert_in_ftp_config="INSERT INTO in_file_config(in_file_config_id,in_file_config_name,inway,"
				+ "username,passwd,server_ip,file_path,dataclassname,"
				+ "filename_rule,is_contain_sub_directory,sub_directory_filename_rule,incremental,"
				+ "is_del,created_user_name,descr) VALUES ('"
				+in_file_config_id+"','"+in_file_config_name+"','"+inway+"','"+username+"','"+passwd+"','"+server_ip+"','"
				+file_path+"','"+dataclassname+"','"
				+filename_rule+"','"+is_contain_sub_directory+"','"+sub_directory_filename_rule+"','"+incremental+"','"+is_del+"','"
				+create_user_name+"','"+descr+"')";
		System.out.println(insert_in_ftp_config);
		
		
		String insert_in_task_config="INSERT INTO task_config(task_config_id,in_config_id,inway"
				+ ") VALUES('"+task_id+"','"+in_file_config_id+"','"+inway+"')";
		
		session.createSQLQuery(insert_in_ftp_config).executeUpdate();
		session.createSQLQuery(insert_in_task_config).executeUpdate();
	}
	
	public static void updateFTPConfig(HashMap<String, Object> map,DBSession session){
		//得到当前时间
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		String currdate =sdf.format(new Date(System.currentTimeMillis()));
		//配置id
		String config_id="";
		if((String) map.get("in_file_config_id")!=null&&(String) map.get("in_file_config_id")!=""){
			config_id=(String) map.get("in_file_config_id");
		}
		//配置名称
		String in_file_config_name="";
		if((String) map.get("in_file_config_name")!=null&&(String) map.get("in_file_config_name")!=""){
			in_file_config_name=(String) map.get("in_file_config_name");
		}
		//获得路径并拆分
		String allPath = (String) map.get("source_path");
		
		
		String dataclassname = (String) map.get("store_path");
		
		//服务器地址
		String server_ip=allPath.substring(allPath.indexOf("//")+2, allPath.indexOf("/", allPath.indexOf("//")+2));
		//用户名
		String username="";
		if((String) map.get("username")!=null&&(String) map.get("username")!=""){
			username=(String) map.get("username");
		}
		//密码
		String passwd="";
		if((String) map.get("passwd")!=null&&(String) map.get("passwd")!=""){
			passwd=(String) map.get("passwd");
		}
		//有效文件名格式
		String filename_rule="";
		if((String) map.get("filename_rule")!=null&&(String) map.get("filename_rule")!=""){
			filename_rule=(String) map.get("filename_rule");
		}
		//目录
		String file_path = "";
		try{
			file_path=allPath.substring(allPath.indexOf("/", allPath.indexOf("//")+2)+1);
		}catch(Exception e){
			file_path = "/";
		}
		//包含子目录
		String is_contain_sub_directory="";
		if((String) map.get("is_contain_sub_directory")!=null&&(String) map.get("is_contain_sub_directory")!=""){
			is_contain_sub_directory=(String) map.get("is_contain_sub_directory");
		}
		//子目录文件名格式
		String sub_directory_filename_rule="";
		if((String) map.get("sub_directory_filename_rule")!=null&&(String) map.get("sub_directory_filename_rule")!=""){
			sub_directory_filename_rule=(String) map.get("sub_directory_filename_rule");
		}
		//增量读取
		String incremental="";
		if((String) map.get("incremental")!=null&&(String) map.get("incremental")!=""){
			incremental=(String) map.get("incremental");
		}
		//删除原路径文件
		String is_del="";
		if((String) map.get("is_del")!=null&&(String) map.get("is_del")!=""){
			is_del=(String) map.get("is_del");
		}

		//备注
		String descr="";
		if((String) map.get("descr")!=null&&(String) map.get("descr")!=""){
			descr=(String) map.get("descr");
		}
		String sql_in_ftp_config = "update in_file_config set "
		+ "in_file_config_name='"+in_file_config_name
		+ "',username='"+username
		+ "',passwd='"+passwd
		+ "',server_ip='"+server_ip
		+ "',file_path='"+file_path
		+ "',filename_rule='"+filename_rule
		+ "',is_contain_sub_directory='"+is_contain_sub_directory
		+ "',sub_directory_filename_rule='"+sub_directory_filename_rule
		+ "',incremental='"+incremental
		+ "',is_del='"+is_del
		+ "',last_updated_date='"+currdate
		+ "',descr='"+descr
		+ "',dataclassname='"+dataclassname
		+ "' where in_file_config_id= '"+config_id+ "'";
		System.out.println(sql_in_ftp_config);
		session.createSQLQuery(sql_in_ftp_config).executeUpdate();
	}
	
	public static void delFTPConfig(HashMap<String, Object> map,DBSession session) throws Exception{
		System.out.println(">>>>>>>>>>>>>>>>.");
		System.out.println(map.toString());
		//配置id 3A5ECE3CD1CC1D48C6D90CB10B6AA570
		String in_config_id="";
		if((String) map.get("in_config_id")!=null&&(String) map.get("in_config_id")!=""){
			in_config_id=(String) map.get("in_config_id");
		}
		//判断是否绑定有处理任务；有，不能删，需先删除配置任务。
		HashMap<String, Object> dataMap = new HashMap<String, Object>();
		dataMap.put("config_id", in_config_id);
		HashMap<String, Object> targetMap = null;
		targetMap = (HashMap<String, Object>) session.createDySQLQuery("UnSDIConfigMgrSql.taskByConfigId",dataMap).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
		if(targetMap.isEmpty()){
			throw new Exception("主任务不存在！");
		}else {
			if(targetMap.get("dh_config_id")!=null&&!"".equals(targetMap.get("dh_config_id"))){
				throw new Exception("绑定有处理任务！");
			}
		}	
		
		//判断是否绑定了定时任务，若绑定了则不能删除
		HashMap<String, Object> targetMap2 = null;
		targetMap2 = (HashMap<String, Object>) session.createDySQLQuery("UnSDIConfigMgrSql.ishassch",dataMap).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询是否绑定了定时任务

		if(!targetMap2.get("tcount").toString().equals("0")){//若绑定了定时任务
			throw new Exception("该任务已绑定定时任务，需首先删除绑定的定时任务！");
		}
		String db_conf ="delete from in_file_batch_info where (in_file_config_id='"+in_config_id+"')";
		//删除配置任务
		String db_config = "delete from in_file_config where (in_file_config_id='"+in_config_id+"')";
		//删除任务
		String task_config = "delete from task_config where (in_config_id='"+in_config_id+"')";
		session.createSQLQuery(db_conf).executeUpdate();
		session.createSQLQuery(db_config).executeUpdate();
		session.createSQLQuery(task_config).executeUpdate();
		session.commit();
	}
}
