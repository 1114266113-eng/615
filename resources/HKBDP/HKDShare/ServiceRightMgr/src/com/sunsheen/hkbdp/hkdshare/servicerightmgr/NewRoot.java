package com.sunsheen.hkbdp.hkdshare.servicerightmgr;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hkbdp.hkdshare.servicecommon.RecordSysLog;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbdp.hkdshare.servicerightmgr.NewRoot")
public class NewRoot {
	@WebRemote
	/*
	 * 添加服务权限
	 */
	public  HashMap<String, Object> addServiceRoot(List<HashMap<String, Object>> data) throws Exception{
		HashMap<String, Object> ret = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getStatelessHibernateSession(); 
		List<HashMap<String, Object>> datas=data;
		session.beginTransaction();
		String id = "";
		try {
			for(int i=0;i<datas.size();i++){
				Map<String, Object> data1=datas.get(i);
				String uuids=UUID.randomUUID().toString().replace("-", "");
				id = uuids;
				data1.put("uuids", uuids);
				session.createDySQLQuery("NewRoot.addService", data1).executeUpdate();
				RecordSysLog.equals("服务接口用户授权", "0", "新增", "给"+data1.get("username")+"用户新增了服务权限", "share_service_user",uuids, "成功");
			} 		
			session.commit();
			ret.put("retcode", "1");
			ret.put("retmsg", "操作成功！");
		} catch (Exception e) {
			e.printStackTrace();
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
	 * 删除服务权限
	 */
	@WebRemote
	public  HashMap<String, Object> delServiceRoot(List<HashMap<String, Object>> data) throws Exception{
		HashMap<String, Object> ret = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getStatelessHibernateSession(); 
		List<HashMap<String, Object>> datas=data;
		session.beginTransaction();
		try {
			for(int i=0;i<datas.size();i++){
				Map<String, Object> data1=datas.get(i);
				session.createDySQLQuery("NewRoot.delService", data1).executeUpdate();
				RecordSysLog.equals("服务接口用户授权", "2", "删除", "给"+data1.get("username")+"用户删除了服务权限", "share_service_user","", "成功");
			} 		
			session.commit();
			ret.put("retcode", "1");
			ret.put("retmsg", "操作成功！");
		} catch (Exception e) {
			e.printStackTrace();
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
	 * 添加资料集权限
	 */
	@WebRemote
	public  HashMap<String, Object> addCatalogRoot(List<HashMap<String, Object>> data) throws Exception{
		HashMap<String, Object> ret = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getStatelessHibernateSession(); 
		List<HashMap<String, Object>> datas=data;
		session.beginTransaction();
		String id = "";
		try {
			for(int i=0;i<datas.size();i++){
				Map<String, Object> data1=datas.get(i);
				String uuids=UUID.randomUUID().toString().replace("-", "");
				id = uuids;
				data1.put("uuids", uuids);
				session.createDySQLQuery("NewRoot.addCatalog", data1).executeUpdate();
				RecordSysLog.equals("服务接口用户授权", "0", "新增", "给"+data1.get("username")+"用户增加了资料集权限", "share_service_user",uuids, "成功");
			} 		
			session.commit();
			ret.put("retcode", "1");
			ret.put("retmsg", "操作成功！");
		} catch (Exception e) {
			e.printStackTrace();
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
	 * 删除资料集权限
	 */
	@WebRemote
	public  HashMap<String, Object> delCatalogRoot(List<HashMap<String, Object>> data) throws Exception{
		HashMap<String, Object> ret = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getStatelessHibernateSession(); 
		List<HashMap<String, Object>> datas=data;
		session.beginTransaction();
		try {
			for(int i=0;i<datas.size();i++){
				Map<String, Object> data1=datas.get(i);
				session.createDySQLQuery("NewRoot.delCatalog", data1).executeUpdate();
				RecordSysLog.equals("服务接口用户授权", "2", "删除", "给"+data1.get("username")+"用户删除了资料集权限", "share_service_user","", "成功");
			} 		
			session.commit();
			ret.put("retcode", "1");
			ret.put("retmsg", "操作成功！");
		} catch (Exception e) {
			e.printStackTrace();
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
