package com.sunsheen.jfids.bigdata.hkdi.ssdi;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.commondb.MongoDBUtils;
import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.jfids.bigdata.hkdi.ssdi.SSDIConfigMgr")
public class SSDIConfigMgr {
	
	@WebRemote
	public static Map<String, Object> addSSDIConfig(HashMap<String, Object> map){
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//判断模式
		session.beginTransaction();
		try{
			//String allPath = (String) map.get("source_path");
			//String inway=allPath.substring(0,allPath.indexOf(":"));
			String inway = ((Map)(map.get("formData"))).get("inway").toString();
			if(inway.equals("html") || inway.equals("xml")){
				FileConfigMgr.addFileConfig(map,session,inway);
			}else if(inway == "mongodb" || inway.equals("mongodb")){
				MongoConfigMgr.addMongoConfig(map, session, inway);
			}else{
				throw new Exception("未支持的类型："+inway);
			}
			session.commit();
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "保存成功！");
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败！"+e.getMessage());
			return retMsg;
		} finally{
			session.close();
		}
		
		return retMsg;
	}
	
	@WebRemote
	public static Map<String, Object> updateSSDIConfig(HashMap<String, Object> map){
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//判断模式
		session.beginTransaction();
		try{
			String inway = ((Map)(map.get("formData"))).get("inway").toString();
			if(inway.equals("html") || inway.equals("xml")){
				FileConfigMgr.updateFileConfig(map,session);
			}else if(inway == "mongodb" || inway.equals("mongodb")){
				MongoConfigMgr.updateMongoConfig(map, session);
			}
			
			else{
				throw new Exception("未支持的类型："+inway);
			}
		
		
			session.commit();
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "保存成功！");
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败！"+e.getMessage());
			return retMsg;
		} finally{
			session.close();
		}
		
		return retMsg;
	}
	
	@WebRemote
	public static Map<String, Object> delSSDIConfig(HashMap<String, Object> map) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//判断模式
		session.beginTransaction();
		try{
			String inway = (String) map.get("inway");
			if(inway.equals("html") || inway.equals("xml")){
				FileConfigMgr.delFileConfig(map,session);
			}else if(inway == "mongodb" || inway.equals("mongodb")){
				MongoConfigMgr.delMongoConfig(map, session);
			}else{
				throw new Exception("未支持的类型："+inway);
			}
			session.commit();
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "保存成功！");
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败！"+e.getMessage());
			return retMsg;
		} finally{
			session.close();
		}
		
		return retMsg;
	}
}
