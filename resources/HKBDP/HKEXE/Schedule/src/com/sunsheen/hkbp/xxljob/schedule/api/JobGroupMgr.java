package com.sunsheen.hkbp.xxljob.schedule.api;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;
/**
 * 执行器管理
 * @author wangbiao
 *
 */
@Name("com.sunsheen.hkbp.xxljob.schedule.api.JobGroupMgr")
public class JobGroupMgr {
	/**
	 * 执行器添加
	 * @param groupConfig
	 * @return
	 */
	@WebRemote
	public Map<String, Object> addGroup(Map<String, Object> groupConfig) {
		Map<String, Object> ret = new HashMap<String, Object>();
		Map<String,Object> map = null;
		try {
			String appName = (String) groupConfig.get("appName");
			String title = (String) groupConfig.get("title");
			int order = ((Double) groupConfig.get("order")).intValue();
			String addressType = (String) groupConfig.get("addressType");
			String addressList = (String) groupConfig.get("addressList");
			
			map = JobGroupAPI.addJobGroup(appName, title, Integer.toString(order), addressType, addressList);
			ret.put("retcode", ((Double) map.get("code")).intValue());
			if(((Double) map.get("code")).intValue()==200){
				ret.put("retmsg", "msg:"+map.get("msg")+";content:"+map.get("content"));
			}else {
				ret.put("retmsg", "msg:"+map.get("msg")+";content:"+map.get("content"));
			}
		} catch (Exception e) {
			e.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "服务器错误："+e.getMessage());
		}
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> delGroup(Map<String, Object> groupConfig){
		Map<String, Object> ret = new HashMap<String, Object>();
		Map<String,Object> map = null;
		try {
			int id = ((Double) groupConfig.get("id")).intValue();
			map = JobGroupAPI.delJobGroup(Integer.toString(id));
			ret.put("retcode", ((Double) map.get("code")).intValue());
			if(((Double) map.get("code")).intValue()==200){
				ret.put("retmsg", "msg:"+map.get("msg")+";content:"+map.get("content"));
			}else {
				ret.put("retmsg", "msg:"+map.get("msg")+";content:"+map.get("content"));
			}
		} catch (Exception e) {
			e.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "服务器错误："+e.getMessage());
		}
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> updateGroup(Map<String, Object> groupConfig){
		Map<String, Object> ret = new HashMap<String, Object>();
		Map<String,Object> map = null;
		try {
			String id = (String) groupConfig.get("id");
			String appName = (String) groupConfig.get("appName");
			String title = (String) groupConfig.get("title");
			int order = ((Double) groupConfig.get("order")).intValue();
			String addressType = (String) groupConfig.get("addressType");
			String addressList = (String) groupConfig.get("addressList");
			map = JobGroupAPI.updateJobGroup(id, appName, title, Integer.toString(order), addressType, addressList);
			ret.put("retcode", ((Double) map.get("code")).intValue());
			if(((Double) map.get("code")).intValue()==200){
				ret.put("retmsg", "msg:"+map.get("msg")+";content:"+map.get("content"));
			}else {
				ret.put("retmsg", "msg:"+map.get("msg")+";content:"+map.get("content"));
			}
		} catch (Exception e) {
			e.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "服务器错误："+e.getMessage());
		}
		return ret;
	}
}
