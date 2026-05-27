package com.sunsheen.jfids.bigdata.govern.audit.rule;

import java.util.HashMap;
import java.util.Map;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoAPI;
import com.sunsheen.jfids.pm.web.rest.api.BaseAPI;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("AuditTaskControlAPI")
@Path("audit/task")

public class AuditTaskControlAPI extends BaseAPI {

	/**
	 * 立即执行任务
	 * @param scheduleId
	 * @return
	 */
	@Path("/trigger")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	@SuppressWarnings("unchecked")
	public Response trigger(@QueryParam("auditRuleId") String auditRuleId) {
		
		System.err.println("audit param: " + auditRuleId);
		DBSession dbSession = DataBaseUtil.getHibernateSession();
		
		Map<String, Object> param = new HashMap<String, Object>();
		param.put("audit_rule_id", auditRuleId);
		dbSession.beginTransaction();
		Map<String, Object> auditRule =	(Map<String, Object>) dbSession.createDySQLQuery("DB_Audit_Rule.auditRuleSelectById", param)
			.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
			.uniqueResult();
		
		if (auditRule == null) {
			return Response.status(Status.BAD_REQUEST).build();
		}
		
		String scheduleId = (String) auditRule.get("scheduler_info_id");
	
		try {
			
			Map<String, Object> res = new JobInfoAPI().triggerJob(scheduleId);
			if (Double.valueOf(res.get("code").toString()).intValue() == 200)
				return Response.ok(res).build();
			else {
				return Response.status(Status.BAD_REQUEST).build();
			}
		} catch (Exception e) {
			return Response.status(400).build();
		}
	}
	
	@Path("/pause")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	@SuppressWarnings("unchecked")
	public Response pause(@QueryParam("auditRuleId") String auditRuleId) {
		DBSession dbSession = DataBaseUtil.getHibernateSession();
		
		Map<String, Object> param = new HashMap<String, Object>();
		param.put("audit_rule_id", auditRuleId);
		dbSession.beginTransaction();
		Map<String, Object> auditRule =	(Map<String, Object>) dbSession.createDySQLQuery("DB_Audit_Rule.auditRuleSelectById", param)
			.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
			.uniqueResult();
		
		if (auditRule == null) {
			return Response.status(Status.BAD_REQUEST).build();
		}
		
		String scheduleId = (String) auditRule.get("scheduler_info_id");
		
		try {
			Map<String, Object> res = new JobInfoAPI().pauseschedule(scheduleId);
			auditRule.put("audit_rule_state", "02");
			int i = dbSession.createDySQLQuery("DB_Audit_Rule.auditRuleUpdate", auditRule).executeUpdate();
			if (i > 0) {
				dbSession.commit();
				return Response.ok(res).build();
			}
			return Response.status(Status.BAD_REQUEST).build();
		} catch (Exception e) {
			return Response.status(400).build();
		}
	}
	
	@Path("/resume")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	@SuppressWarnings("unchecked")
	public Response restore(@QueryParam("auditRuleId") String auditRuleId) {
		DBSession dbSession = DataBaseUtil.getHibernateSession();
		
		Map<String, Object> param = new HashMap<String, Object>();
		param.put("audit_rule_id", auditRuleId);
		dbSession.beginTransaction();
		Map<String, Object> auditRule =	(Map<String, Object>) dbSession.createDySQLQuery("DB_Audit_Rule.auditRuleSelectById", param)
			.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
			.uniqueResult();
		
		if (auditRule == null) {
			return Response.status(Status.BAD_REQUEST).build();
		}
		
		String scheduleId = (String) auditRule.get("scheduler_info_id");
		
		try {
			Map<String, Object> res = new JobInfoAPI().resumeschedule(scheduleId);
			auditRule.put("audit_rule_state", "01");
			int i = dbSession.createDySQLQuery("DB_Audit_Rule.auditRuleUpdate", auditRule).executeUpdate();
			if (i > 0) {
				dbSession.commit();
				return Response.ok(res).build();
			}
			return Response.status(Status.BAD_REQUEST).build();
		} catch (Exception e) {
			return Response.status(400).build();
		}
	}
}
