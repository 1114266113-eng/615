package com.sunsheen.hkbdp.hkdshare.servicepublish;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.log.SysLog;
import com.sunsheen.hkbdp.hkdshare.servicecommon.RecordSysLog;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbdp.hkdshare.servicepublish.Publish")
public class Publish {
	@WebRemote
	/*
	 * 发布
	 */
	public  Map<String, Object> publish(HashMap<String, Object> data) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
			DBSession session = DataBaseUtil.getStatelessHibernateSession(); 
			session.beginTransaction();
			try {
				session.createDySQLQuery("Publish.publish", data).executeUpdate();
				session.commit();
				RecordSysLog.equals("服务接口发布", "1", "修改", "发布了服务接口："+data.get("servicecode"), "share_service", data.get("service_id")+"", "成功");
				ret.put("retcode", "1");
				ret.put("retmsg", "操作成功！");
			} catch (Exception e) {
				e.printStackTrace();
				RecordSysLog.equals("服务接口发布", "1", "修改", "发布了服务接口："+data.get("servicecode"), "share_service", data.get("service_id")+"", "失败");
				ret.put("retcode", "0");
				ret.put("retmsg", "操作失败");
				session.rollback();			
				// TODO: handle exception
			}finally{
				
				session.close();    //关闭连接
			}
		return ret;
	}
	/*
	 * 停止发布
	 */
	@WebRemote
	public  HashMap<String, Object> stop(HashMap<String, Object> data) throws Exception{
		HashMap<String, Object> ret = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getStatelessHibernateSession(); 
		session.beginTransaction();
		try {
			session.createDySQLQuery("Publish.stop", data).executeUpdate();
			session.commit();
			RecordSysLog.equals("服务接口发布", "1", "修改", "停止了服务接口："+data.get("servicecode"), "share_service", data.get("service_id")+"", "成功");
			ret.put("retcode", "1");
			ret.put("retmsg", "操作成功！");
		} catch (Exception e) {
			e.printStackTrace();
			RecordSysLog.equals("服务接口发布", "1", "修改", "停止了服务接口："+data.get("servicecode"), "share_service", data.get("service_id")+"", "失败");
			ret.put("retcode", "0");
			ret.put("retmsg", "操作失败");
			session.rollback();			
			// TODO: handle exception
		}finally{
			
			session.close();    //关闭连接
		}
		return ret;
	}
}
