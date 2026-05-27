package com.sunsheen.hkbp.di.exe;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.sunsheen.jfids.system.database.DBSession;


public class BatchIn {
	public void insertBatch(String taskId,String successnum,String failnum,String batch,String starttime,String endtime,String inway,DBSession session){
		Map paramMap = new HashMap();
		paramMap.put("in_batch_id", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32));
		paramMap.put("taskid", taskId);
		paramMap.put("successnum", successnum);
		paramMap.put("failnum", failnum);
		paramMap.put("batch", batch);
		paramMap.put("starttime", starttime);
		paramMap.put("endtime", endtime);
		paramMap.put("inway", inway);
		
		session.createDySQLQuery("BatchMgr.initBatch", paramMap).executeUpdate();
		
	}
}
