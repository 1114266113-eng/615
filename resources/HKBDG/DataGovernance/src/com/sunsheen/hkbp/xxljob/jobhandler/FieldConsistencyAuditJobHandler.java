package com.sunsheen.hkbp.xxljob.jobhandler;

import org.springframework.stereotype.Component;

import com.xxl.job.core.handler.annotation.JobHander;

/**
 * 字段一致性稽核
 * 用于检测两表相同字段的值是否一致
 * 
 * @author 14902
 *
 */
@JobHander(value = "FieldConsistencyAuditJobHandler")
@Component
public class FieldConsistencyAuditJobHandler extends AbsDBAuditJobHandler {

	@Override
	public String auditRuleName() {
		return "FieldConsistencyAuditRule";
	}

}
