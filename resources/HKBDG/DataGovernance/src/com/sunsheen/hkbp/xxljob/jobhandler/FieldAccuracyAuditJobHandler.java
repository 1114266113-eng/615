package com.sunsheen.hkbp.xxljob.jobhandler;

import org.springframework.stereotype.Component;

import com.xxl.job.core.handler.annotation.JobHander;

@JobHander("FieldAccuracyAuditJobHandler")
@Component
public class FieldAccuracyAuditJobHandler extends AbsDBAuditJobHandler {

	@Override
	public String auditRuleName() {
		return "FieldAccuracyAuditRule";
	}

}
