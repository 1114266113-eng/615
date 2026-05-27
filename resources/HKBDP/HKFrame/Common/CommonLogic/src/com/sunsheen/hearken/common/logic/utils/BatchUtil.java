package com.sunsheen.hearken.common.logic.utils;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.sunsheen.jfids.system.sysman.ISysUser;

public class BatchUtil {
	
	public static Map<String, Object> getBatch(){
		Map<String, Object> retMap = new HashMap<String, Object>();
		Date startTime = new Date();
		String batch = new java.text.SimpleDateFormat("yyyyMMddHHmmss").format(startTime);
		String inbatid = UUID.randomUUID().toString().replaceAll("-", "");
		retMap.put("batch", batch);
//		retMap.put("starttime", new java.text.SimpleDateFormat("YYYY-MM-dd HH:mm:ss").format(startTime));
		retMap.put("inbatid", inbatid);
		return retMap;
	}
	
	/**
	 * 组装批次数据
	 * @param batch
	 * @param success
	 * @param faild
	 * @return
	 */
	public static Map<String, Object> packBatchData(Map<String, Object> batch, String dataclassid, int success, int faild, String inway, String changeType, ISysUser currUser) {
		//
		String userid = "";
		String username = "";
		String departid = "";
		System.out.println(currUser);
		if (currUser != null ){
			userid = currUser.getId(); 
			departid = currUser.getDepart().get(0).getId();
			username = currUser.getUsername();
		}
		System.out.println("depID:"+departid);
		batch.put("failnum", faild);   //失败条数
		batch.put("successnum",success);  //成功条数
		batch.put("inway", inway);  //接入方式
		batch.put("dataclassid", dataclassid);  //数据类Id
		batch.put("changetype", changeType);  //
		batch.put("created_user_departid", departid);
		batch.put("created_user_id",userid);
		batch.put("created_user_name",username);
		batch.put("extend1", "");
		batch.put("extend2", "");
		batch.put("extend3", "");
		batch.put("extend4", "");
		batch.put("extend5", "");
		batch.put("security_level", 0);
		batch.put("memo", "");
		return batch;
	}
	
}
