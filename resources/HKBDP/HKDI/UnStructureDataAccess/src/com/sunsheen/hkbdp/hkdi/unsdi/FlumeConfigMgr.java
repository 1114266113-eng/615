package com.sunsheen.hkbdp.hkdi.unsdi;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.UUID;

import org.hibernate.transform.Transformers;

import com.sunsheen.hearken.common.config.VelocityUtil;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;

public class FlumeConfigMgr {
	
	public static void addFlumeConfig(HashMap<String, Object> map,DBSession session,String inway) throws Exception{

		//配置id
		String in_file_config_id= "";
		if((String) map.get("in_file_config_id")!=null&&(String) map.get("in_file_config_id")!=""){
			in_file_config_id=(String) map.get("in_file_config_id");
		}
		//目录
		String file_path = "";	
		if((String) map.get("source_path")!=null&&(String) map.get("source_path")!=""){
			file_path=(String) map.get("source_path");
		}
		//备注
		String descr="";
		if((String) map.get("descr")!=null&&(String) map.get("descr")!=""){
			descr=(String) map.get("descr");
		}
		//hdfs文件大小
		String hdfsfilesize="";
		if((String) map.get("hdfsfilesize")!=null&&(String) map.get("hdfsfilesize")!=""){
			hdfsfilesize=(String) map.get("hdfsfilesize");
		}
		//有效文件名后缀
		String filename_rule="";
		if((String) map.get("filename_rule")!=null&&(String) map.get("filename_rule")!=""){
			filename_rule=(String) map.get("filename_rule");
		}
		//文件名前缀
		String fileprefix="";
		if((String) map.get("fileprefix")!=null&&(String) map.get("fileprefix")!=""){
			fileprefix=(String) map.get("fileprefix");
		}
		//配置名称
		String in_file_config_name="";
		if((String) map.get("in_file_config_name")!=null&&(String) map.get("in_file_config_name")!=""){
			in_file_config_name=(String) map.get("in_file_config_name");
		}
		String create_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		String task_id = UUID.randomUUID().toString().replace("-", "").substring(0, 32);
		
		String insert_in_ftp_config="INSERT INTO in_file_config(in_file_config_id,in_file_config_name,inway,"
				+ "file_path,"
				+ "created_user_name,descr,fileprefix,filename_rule,hdfsfilesize) VALUES ('"
				+in_file_config_id+"','"+in_file_config_name+"','"+inway+"','"
				+file_path+"','"
				+create_user_name+"','"+descr+"','"+fileprefix+"','"+filename_rule+"','"+hdfsfilesize+"')";
		System.out.println(insert_in_ftp_config);
		
		
		String insert_in_task_config="INSERT INTO task_config(task_config_id,in_config_id,inway"
				+ ") VALUES('"+task_id+"','"+in_file_config_id+"','"+inway+"')";
		
		session.createSQLQuery(insert_in_ftp_config).executeUpdate();
		session.createSQLQuery(insert_in_task_config).executeUpdate();
		
		//同时生成相应配置文件
		map.put("hdfspath", Configs.get("DataInConfigs.flumeinhdfspath"));
		map.put("file_path", file_path);
		createFlumeConfigFile(map);
	}
	
	public static void updateFlumeConfig(HashMap<String, Object> map,DBSession session) throws Exception{
		//得到当前时间
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		String currdate =sdf.format(new Date(System.currentTimeMillis()));
		//配置id
		String in_file_config_id= "";
		if((String) map.get("in_file_config_id")!=null&&(String) map.get("in_file_config_id")!=""){
			in_file_config_id=(String) map.get("in_file_config_id");
		}
		//目录
		String file_path = "";	
		if((String) map.get("source_path")!=null&&(String) map.get("source_path")!=""){
			file_path=(String) map.get("source_path");
		}
		//备注
		String descr="";
		if((String) map.get("descr")!=null&&(String) map.get("descr")!=""){
			descr=(String) map.get("descr");
		}
		//文件名前缀
		String fileprefix="";
		if((String) map.get("fileprefix")!=null&&(String) map.get("fileprefix")!=""){
			fileprefix=(String) map.get("fileprefix");
		}
		//配置名称
		String in_file_config_name="";
		if((String) map.get("in_file_config_name")!=null&&(String) map.get("in_file_config_name")!=""){
			in_file_config_name=(String) map.get("in_file_config_name");
		}
		//hdfs文件大小
		String hdfsfilesize="";
		if((String) map.get("hdfsfilesize")!=null&&(String) map.get("hdfsfilesize")!=""){
			hdfsfilesize=(String) map.get("hdfsfilesize");
		}
		//有效文件名后缀
		String filename_rule="";
		if((String) map.get("filename_rule")!=null&&(String) map.get("filename_rule")!=""){
			filename_rule=(String) map.get("filename_rule");
		}
		
		String sql_in_ftp_config = "update in_file_config set "
		+ "in_file_config_name='"+in_file_config_name
		+ "',file_path='"+file_path
		+ "',last_updated_date='"+currdate
		+ "',descr='"+descr
		+ "',fileprefix='"+fileprefix
		+ "',filename_rule='"+filename_rule
		+ "',hdfsfilesize='"+hdfsfilesize
		+ "' where in_file_config_id= '"+in_file_config_id+ "'";
		session.createSQLQuery(sql_in_ftp_config).executeUpdate();
		//同时生成相应配置文件
		map.put("hdfspath", Configs.get("DataInConfigs.ftpinhdfspath"));
		map.put("file_path", file_path);
		createFlumeConfigFile(map);
	}
	
	public static void delFlumeConfig(HashMap<String, Object> map,DBSession session) throws Exception{
		//配置id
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
		//删除配置任务
		String db_config = "delete from in_file_config where (in_file_config_id='"+in_config_id+"')";
		//删除任务
		String task_config = "delete from task_config where (in_config_id='"+in_config_id+"')";
		
		session.createSQLQuery(db_config).executeUpdate();
		session.createSQLQuery(task_config).executeUpdate();
		session.commit();
	}
	
	public static void createFlumeConfigFile(HashMap<String, Object> map) throws Exception{
		//获取class路径
		String p = new Object() {
	        public String getPath() {
	            return this.getClass().getResource("/").getPath();
	        }
		}.getPath();
		
		String fileString = VelocityUtil.getVmString(map, Configs.get("DataInConfigs.flumeInVmName"), p+Configs.get("DataInConfigs.dataInVmPath"));
		//System.out.println("fileString="+fileString);
		if(fileString==""||"".equals(fileString)){
			throw new Exception("模板文件替换出错！");
		}
		File f = new File(p+Configs.get("DataInConfigs.flumeInConfigPath")+"flume_"+map.get("in_file_config_id")+".conf");
		// 如果文件夹不存在则创建
		if(!f.getParentFile().exists()){
		    f.getParentFile().mkdirs();//创建文件夹
		}
		f.createNewFile();
		FileWriter fw = new FileWriter(f);
		fw.write(fileString);
		fw.flush();
		fw.close();
	}
}
