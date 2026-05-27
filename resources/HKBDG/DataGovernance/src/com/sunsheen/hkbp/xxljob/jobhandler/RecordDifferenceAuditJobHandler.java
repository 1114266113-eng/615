package com.sunsheen.hkbp.xxljob.jobhandler;

import org.springframework.stereotype.Component;

import com.xxl.job.core.handler.annotation.JobHander;

/**
 * 记录差异性稽核
 * @author 14902
 *
 */
@JobHander("RecordDifferenceAuditJobHandler")
@Component
public class RecordDifferenceAuditJobHandler extends AbsDBAuditJobHandler {

	@Override
	public String auditRuleName() {
		return "RecordDifferenceAuditRule";
	}
	

}
