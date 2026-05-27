package com.sunsheen.jfids.bigdata.hkdi.ssdi;

import java.util.ArrayList;
import java.util.HashMap;


import com.sunsheen.jfids.system.database.DBSession;

public class MongoConfigMgr {
	
	public static void addMongoConfig(HashMap<String, Object> map,DBSession session,String inway) throws Exception{

		//表单中的数据：
		HashMap<String,Object> formDatas = (HashMap<String, Object>) map.get("formData");
		//表格中的数据：
		ArrayList gridDatas = (ArrayList) map.get("gridData");
		
		String user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		formDatas.put("created_user_name", user_name);
		formDatas.put("last_updated_user_name", user_name);
		session.createDySQLQuery("SSDIConfigMgrSql.initMongodbSSDIConfig", formDatas).executeUpdate();
		addmappings(gridDatas,session);
	}
	
	public static void updateMongoConfig(HashMap<String, Object> map,DBSession session) throws Exception{
		//表单中的数据：
		HashMap<String,Object> formDatas = (HashMap<String, Object>) map.get("formData");
		//表格中的数据：
		ArrayList gridDatas = (ArrayList) map.get("gridData");
		
		String user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		formDatas.put("last_updated_user_name", user_name);
		
		session.createDySQLQuery("SSDIConfigMgrSql.updateMongodbSSDIConfig", formDatas).executeUpdate();
		deletemappings(formDatas, session);
		addmappings(gridDatas,session);
	}
	
	public static void delMongoConfig(HashMap<String, Object> map,DBSession session) throws Exception{
		//配置id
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
