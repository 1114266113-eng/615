package com.sunsheen.hkbdp.hkdi.unsdi;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbdp.hkdi.unsdi.UnSDIConfigMgr")
public class UnSDIConfigMgr {
	
	@WebRemote
	public static Map<String, Object> addUnSDIConfig(HashMap<String, Object> map){
		System.out.println("新增 >>>>>>>>>>>>>>>>>>>>>>>.");
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//判断模式
		session.beginTransaction();
		try{
			String allPath = (String) map.get("source_path");
			//String inway=allPath.substring(0,allPath.indexOf(":"));
			String inway = (String)map.get("inway");
			if(inway == "ftp" || inway.equals("ftp")){
				FTPConfigMgr.addFTPConfig(map,session,inway);
			}else if(inway == "flume" || inway.equals("flume")){
				FlumeConfigMgr.addFlumeConfig(map, session, inway);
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
	public static Map<String, Object> updateUnSDIConfig(HashMap<String, Object> map){
		System.out.println("修改 >>>>>>>>>>>>>>>>>.");
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//判断模式
		session.beginTransaction();
		try{
			String inway = (String) map.get("inway");
			if(inway == "ftp" || inway.equals("ftp")){
				FTPConfigMgr.updateFTPConfig(map,session);
			}else if(inway == "flume" || inway.equals("flume")){
				FlumeConfigMgr.updateFlumeConfig(map, session);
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
	public static Map<String, Object> delUnSDIConfig(HashMap<String, Object> map) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		//判断模式
		session.beginTransaction();
		try{
			String inway = (String) map.get("inway");
			if(inway == "ftp" || inway.equals("ftp")){
				FTPConfigMgr.delFTPConfig(map,session);
			}else if(inway == "flume" || inway.equals("flume")){
				FlumeConfigMgr.delFlumeConfig(map, session);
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
