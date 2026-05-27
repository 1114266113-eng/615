package com.sunsheen.hkbp.xxljob.schedule.api;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import com.sunsheen.hearken.common.config.ReadConfig;
import com.sunsheen.hkbp.common.net.http.HttpUtils;
import com.sunsheen.jfids.gson.Gson;

/**
 * 
 * @author wangbiao
 *
 */
public class JobGroupAPI {

	/**
	 * 新增执行器
	 * 
	 * @param appName
	 * @param title
	 * @param order
	 * @param addressType
	 * @param addressList
	 * @return
	 * @throws IOException
	 */
	public static Map<String, Object> addJobGroup(String appName, String title,
			String order, String addressType, String addressList)
			throws Exception {
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("appName", appName);
		params.put("title", title);
		params.put("order", order);
		params.put("addressType", addressType);
		params.put("addressList", addressList);
		String ret = HttpUtils.post(ScheduleUtils.getUrl(
				ReadConfig.getConfig("ScheduleCenter.JobGroup"),
				ReadConfig.getConfig("ScheduleCenter.JobGroupAdd")), params);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}

	/**
	 * 修改执行器
	 * 
	 * @param id
	 * @param appName
	 * @param title
	 * @param order
	 * @param addressType
	 * @param addressList
	 * @return
	 * @throws IOException
	 */
	public static Map<String, Object> updateJobGroup(String id, String appName,
			String title, String order, String addressType, String addressList)
			throws Exception {
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("id", id);
		params.put("appName", appName);
		params.put("title", title);
		params.put("order", order);
		params.put("addressType", addressType);
		params.put("addressList", addressList);
		String ret = HttpUtils.post(ScheduleUtils.getUrl(
				ReadConfig.getConfig("ScheduleCenter.JobGroup"),
				ReadConfig.getConfig("ScheduleCenter.JobGroupUpdate")), params);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}

	/**
	 * 删除执行器
	 * 
	 * @param id
	 * @return
	 * @throws IOException
	 */
	@SuppressWarnings("unchecked")
	public static Map<String, Object> delJobGroup(String id) throws Exception {
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("id", id);
		String ret = HttpUtils.post(ScheduleUtils.getUrl(
				ReadConfig.getConfig("ScheduleCenter.JobGroup"),
				ReadConfig.getConfig("ScheduleCenter.JobGroupDel")), params);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}
}
