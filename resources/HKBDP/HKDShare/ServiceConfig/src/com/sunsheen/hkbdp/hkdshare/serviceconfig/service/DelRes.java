package com.sunsheen.hkbdp.hkdshare.serviceconfig.service;

import java.util.HashMap;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.IdsDataBaseUtil;
@Name("com.sunsheen.hkbdp.hkdshare.serviceconfig.service.DelRes")
public class DelRes {
	@WebRemote
	public HashMap<String, Object> DelDetail(String id) throws Exception {
		HashMap<String, Object> ret = new HashMap<String, Object>();
		int account = 0;
		DBSession hibernateSession =  IdsDataBaseUtil.getHibernateSession();
		HashMap<String, Object> hashMap=new HashMap<String, Object>();
		try {
			hashMap.put("id", id);
			account  = hibernateSession.createDySQLQuery("DataTree.delRes", hashMap).executeUpdate();
			if(account > 0 ){
				ret.put("retcode", '1');
				ret.put("retmsg", "数据删除成功！");
			}
		} catch (Exception e) {
			ret.put("retcode", '0');
			ret.put("retmsg", "数据删除失败!");
		}
		return ret;
	}
	
	@WebRemote
	public HashMap<String, Object> DelItem(String id) throws Exception {
		HashMap<String, Object> ret = new HashMap<String, Object>();
		int account = 0;
		DBSession hibernateSession =  IdsDataBaseUtil.getHibernateSession();
		HashMap<String, Object> hashMap=new HashMap<String, Object>();
		try {
			hashMap.put("id", id);
			account  = hibernateSession.createDySQLQuery("Item.delShareItem", hashMap).executeUpdate();
			if(account >= 0 ){
				ret.put("retcode", '1');
				ret.put("retmsg", "数据删除成功！");
			}
		} catch (Exception e) {
			ret.put("retcode", '0');
			ret.put("retmsg", "数据删除失败!");
		}
		return ret;
	}
}
