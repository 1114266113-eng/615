package com.sunsheen.hkbp.xxljob.schd;

import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.IJobHandler;

public class EmptyJobHandler extends IJobHandler {
	public ReturnT<String> execute(String... params) throws Exception { 
		return ReturnT.SUCCESS;
	}
}
