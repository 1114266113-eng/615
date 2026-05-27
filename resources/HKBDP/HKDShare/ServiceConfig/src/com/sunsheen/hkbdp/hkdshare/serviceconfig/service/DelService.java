package com.sunsheen.hkbdp.hkdshare.serviceconfig.service;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.log.SysLog;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.IdsDataBaseUtil;
@Name("com.sunsheen.hkbdp.hkdshare.serviceconfig.service.DelService")
public class DelService {
	DBSession session =   IdsDataBaseUtil.getHibernateSession();
	@WebRemote
	public Map<String, String> deleteData(Map data) {
		Map<String, String> retData = new HashMap<String, String>();
		String serviceid = null;
		if (data.get("service_id") != null) {
			serviceid = data.get("service_id").toString();
		}
		System.out.println("111111111"+serviceid);
		session.beginTransaction();
		try {
			if (delData(serviceid)) {
				retData.put("retcode", "1");
				retData.put("retmsg", "删除成功");
			}
			else{
				session.rollback();
				retData.put("retcode", "0");
				retData.put("retmsg", "数据删除失败，请联系系统管理员");
			}
			session.commit();
			SysLog.saveOpLog("服务配置", "2", "删除", "删除服务接口接口", "share_service", serviceid, "成功");
		}catch(Exception e){
			SysLog.saveOpLog("服务配置", "2", "删除", "删除服务接口接口", "share_service", serviceid, "失败");
			e.printStackTrace();
			session.rollback();
			retData.put("retcode", "0");
			retData.put("retmsg", "操作错误，请联系系统管理员");	
		}
		return retData;
	}
	//删除数据库中的数据
	private boolean delData(String serviceid) {
		try {
			session.createSQLQuery("delete from share_rescatalog_detail where service_id='"+serviceid+"'")
				.executeUpdate();  //删除服务资料集关联表
			session.createSQLQuery("delete from share_service_item where service_id='"+serviceid+"'")
				.executeUpdate(); //删除服务参数表
			session.createSQLQuery("delete from share_service_docs where service_id='"+serviceid+"'")
				.executeUpdate(); //删除接口文档表
			session.createSQLQuery("delete from share_service_user where service_id='"+serviceid+"'")
			.executeUpdate(); //删除用户授权表
			session.createSQLQuery("delete from share_service where service_id='"+serviceid+"'")
				.executeUpdate();  //删除接口服务主表
			return true;
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}
	}
}
