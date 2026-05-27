package com.sunsheen.jfids.bigdata.govern.audit.rule.audit;

import java.io.File;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.config.ReadConfig;
import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoAPI;
import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.jfids.bigdata.govern.audit.rule.audit.AuditRuleConfigManager")
public class AuditRuleConfigManager {
	@WebRemote
	public Map<String, Object> add(Map<String, Object> rules) {
		System.out.println("rules:" +  rules);
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		String jobid = UUID.randomUUID().toString();
		String audit_rule_id = UUID.randomUUID().toString();
		rules.put("audit_rule_id", audit_rule_id);
		rules.put("scheduler_info_id", jobid);
		rules.put("create_time", new Date());
		rules.put("update_time", new Date());
		rules.put("creator", Session.getCurrUser().getUsername());
		rules.put("audit_rule_state", "01");
		String glueType;
		String glueRemark;
		String glueSource;
		String executorHandler;
		if ("N".equals(rules.get("glue_type"))) {
			executorHandler = (String) rules.get("executorHandler");
			glueType = "BEAN";
			glueRemark = "";
			glueSource = "";
		} else {
			executorHandler = "";
			glueType = "GLUE_GROOVY";
			glueRemark = "GLUE代码初始化";
			glueSource = ReadConfig.getConfig("ScheduleConfig.glueJavaSource");
			rules.put(
					"audit_rule_class",
					ReadConfig.getConfig("ScheduleCenter.BaseUrl")
							+ File.separator
							+ ReadConfig.getConfig("ScheduleCenter.JobCode")
							+ "?jobId=" + jobid);
		}
		dbSession.beginTransaction();
		int i = dbSession.createDySQLQuery(
				"DB_Audit_Rule.auditRuleInsert", rules)
				.executeUpdate();
		if (i > 0) {
			String id = (String) rules.get("scheduler_info_id");
			String jobGroup;
			if (rules.get("jobGroup") instanceof String) {
				jobGroup = (String) rules.get("jobGroup");
			} else {
				jobGroup = Double.valueOf(rules.get("jobGroup").toString()).intValue() + "";
			}
			String jobCron = (String) rules.get("jobCron");
			String jobDesc = (String) rules.get("comment");
			String author = Session.getCurrUser().getUsername();
			String alarmEmail = (String) rules.get("alarmEmail");
			String executorRouteStrategy = "LEAST_RECENTLY_USED";
			String executorBlockStrategy = "DISCARD_LATER";
			String executorFailStrategy = "FAIL_ALARM";
			String executorParam = "";
			if (rules.get("audit_rule_params") != null
					&& !"".equals(rules.get("audit_rule_params"))) {
				executorParam = rules.get("audit_rule_id") + ","
						+ rules.get("acquisition_rule_ids") + ","
						+ rules.get("audit_rule_params");
			} else {
				executorParam = rules.get("audit_rule_id") + ","
						+ rules.get("acquisition_rule_ids");
			}
			String childJobKey = "";
			try {
				Map<String, Object> map = new JobInfoAPI().addschedule(id,
						jobGroup, jobCron, jobDesc, author, alarmEmail,
						executorRouteStrategy, executorHandler, executorParam,
						executorBlockStrategy, executorFailStrategy, glueType,
						glueSource, glueRemark, childJobKey);

				if (((Double) map.get("code")).intValue() == 200) {
					ret.put("code", ReturnT.SUCCESS_CODE);
					ret.put("msg", "添加成功");
					dbSession.commit();
				} else {
					ret.put("code", ReturnT.FAIL_CODE);
					ret.put("msg", "添加失败");
					dbSession.rollback();
				}
			} catch (Exception e) {
				ret.put("code", ReturnT.FAIL_CODE);
				ret.put("msg", e.getMessage());
				dbSession.rollback();
				e.printStackTrace();
			}
		}
		dbSession.close();
		return ret;
	}

	@SuppressWarnings("unchecked")
	@WebRemote
	public Map<String, Object> update(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		rules.put("update_time", new Date());
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		Map<String, Object> oriRule = (Map<String, Object>) dbSession
				.createDySQLQuery("DB_Audit_Rule.auditRuleSelectById", rules)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		rules.put("audit_rule_state", oriRule.get("audit_rule_state"));
		dbSession.beginTransaction();
		int i = dbSession.createDySQLQuery(
				"DB_Audit_Rule.auditRuleUpdate", rules)
				.executeUpdate();
		if (i > 0) {
			String id = (String) rules.get("scheduler_info_id");
			String jobCron = (String) rules.get("jobCron");
			String jobDesc = (String) rules.get("comment");
			String author = Session.getCurrUser().getUsername();
			String alarmEmail = (String) rules.get("alarmEmail");
			String executorRouteStrategy = "LEAST_RECENTLY_USED";
			String executorHandler = (String) rules.get("executorHandler");
			String executorParam = "";
			String childJobKey = "";
			if (rules.get("audit_rule_params") != null
					&& !"".equals(rules.get("audit_rule_params"))) {
				executorParam = rules.get("audit_rule_id") + ","
						+ rules.get("acquisition_rule_ids") + ","
						+ rules.get("audit_rule_params");
			} else {
				executorParam = rules.get("audit_rule_id") + ","
						+ rules.get("acquisition_rule_ids");
			}
			String executorBlockStrategy = "DISCARD_LATER";
			String executorFailStrategy = "FAIL_ALARM";
			try {
				Map<String, Object> map = new JobInfoAPI().reschedule(id,
						jobCron, jobDesc, author, alarmEmail, executorHandler,
						executorParam, executorBlockStrategy,
						executorFailStrategy, childJobKey,
						executorRouteStrategy);

				if (((Double) map.get("code")).intValue() == 200) {
					ret.put("code", ReturnT.SUCCESS_CODE);
					ret.put("msg", "修改成功");
					dbSession.commit();
				} else {
					ret.put("code", ReturnT.FAIL_CODE);
					ret.put("msg", "修改失败");
					dbSession.rollback();
				}
			} catch (Exception e) {
				ret.put("code", ReturnT.FAIL_CODE);
				ret.put("msg", e.getMessage());
				dbSession.rollback();
				e.printStackTrace();
			}
		}
		dbSession.close();
		return ret;

	}

	@WebRemote
	public Map<String, Object> del(List<Map<String, Object>> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		dbSession.beginTransaction();
		for (int i = 0; i < rules.size(); i++) {
			int j = dbSession.createDySQLQuery(
					"DB_Audit_Rule.auditRuleDelete", rules.get(i))
					.executeUpdate();
			if (j > 0) {
				String id = (String) rules.get(i).get("scheduler_info_id");
				try {
					Map<String, Object> map = new JobInfoAPI().delschedule(id);
					if (((Double) map.get("code")).intValue() == 200) {
						ret.put("code", ReturnT.SUCCESS_CODE);
						ret.put("msg", "删除成功");
					} else {
						ret.put("code", ReturnT.FAIL_CODE);
						ret.put("msg", "删除失败");
						dbSession.rollback();
						dbSession.close();
						return ret;
					}
				} catch (Exception e) {
					ret.put("code", ReturnT.FAIL_CODE);
					ret.put("msg", e.getMessage());
					dbSession.rollback();
					dbSession.close();
					e.printStackTrace();
					return ret;
				}
			}

		}
		dbSession.commit();
		dbSession.close();
		return ret;

	}
}
