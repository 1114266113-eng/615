package com.sunsheen.jfids.bigdata.hkdi.ssdi;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.HashMap;

import org.hibernate.transform.Transformers;

import com.sunsheen.hearken.common.config.VelocityUtil;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;

public class FileConfigMgr {
	
	public static void addFileConfig(HashMap<String, Object> map,DBSession session,String inway) throws Exception{

		//表单中的数据：
		HashMap<String,Object> formDatas = (HashMap<String, Object>) map.get("formData");
		//表格中的数据：
		ArrayList gridDatas = (ArrayList) map.get("gridData");
		
		String user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		formDatas.put("created_user_name", user_name);
		formDatas.put("last_updated_user_name", user_name);
		session.createDySQLQuery("SSDIConfigMgrSql.initXmlSSDIConfig", formDatas).executeUpdate();
		addmappings(gridDatas,session);
	}
	
	public static void updateFileConfig(HashMap<String, Object> map,DBSession session) throws Exception{
		//表单中的数据：
		HashMap<String,Object> formDatas = (HashMap<String, Object>) map.get("formData");
		//表格中的数据：
		ArrayList gridDatas = (ArrayList) map.get("gridData");
		
		String user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		formDatas.put("last_updated_user_name", user_name);
		
		session.createDySQLQuery("SSDIConfigMgrSql.updateXmlSSDIConfig", formDatas).executeUpdate();
		deletemappings(formDatas, session);
		addmappings(gridDatas,session);
		
	}
	
	public static void delFileConfig(HashMap<String, Object> map,DBSession session) throws Exception{
		String in_config_id="";
		if((String) map.get("configid")!=null&&(String) map.get("configid")!=""){
			in_config_id=(String) map.get("configid");
		}
		HashMap<String, Object> dataMap = new HashMap<String, Object>();
		dataMap.put("config_id", in_config_id);
		dataMap.put("configid", in_config_id);
		
		//删除配置
		String db_config = "delete from in_ss_config where configid='"+in_config_id+"'";
		deletemappings(dataMap, session);
		session.createSQLQuery(db_config).executeUpdate();
	}
	
	public static void createFlumeConfigFile(HashMap<String, Object> map) throws Exception{
		//获取class路径
		String p = new Object() {
	        public String getPath() {
	            return this.getClass().getResource("/").getPath();
	        }
		}.getPath().substring(1);
		
		String fileString = VelocityUtil.getVmString(map, Configs.get("DataInConfigs.flumeInVmName"), p+Configs.get("DataInConfigs.dataInVmPath"));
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
	
	public static void addmappings(ArrayList list,DBSession session) throws Exception{
		for(int a=0;a<list.size();a++){
			HashMap map=(HashMap) list.get(a);
			session.createDySQLQuery("SSDIConfigMgrSql.initXmlSSDIMappingConfig", map).executeUpdate();
		}
	}
	
	public static void deletemappings(HashMap map,DBSession session){
		session.createDySQLQuery("SSDIConfigMgrSql.delXmlSSDIMappingConfig", map).executeUpdate();
	}
}
