package com.sunsheen.hkbp.xxljob.schd;

import com.sunsheen.hkbp.xxljob.mapper.XxlJobInfo;
import com.xxl.job.core.handler.IJobHandler;

public interface IScheduledTaskExecutor {
	/**
	 * 真实执行器
	 * 
	 * @param jobHandler
	 * @param params
	 * @throws Exception
	 */
	void runExecutor(IJobHandler jobHandler, XxlJobInfo params) throws Exception; 
}
