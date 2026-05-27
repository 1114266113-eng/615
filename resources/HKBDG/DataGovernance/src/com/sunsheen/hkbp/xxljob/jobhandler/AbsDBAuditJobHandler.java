package com.sunsheen.hkbp.xxljob.jobhandler;

import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.github.kevinsawicki.http.HttpRequest;
import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.IJobHandler;
import com.xxl.job.core.log.XxlJobLogger;

/**
 * 数据库稽核任务
 * 
 * @author 14902
 *
 */
public abstract class AbsDBAuditJobHandler extends IJobHandler {
	
	private Gson gson = new Gson();

	public AbsDBAuditJobHandler() {}

	@SuppressWarnings("unchecked")
	@Override
	public ReturnT<String> execute(String... params) throws Exception {
		XxlJobLogger.log("===============AbsDBAuditJobHandler===========");
		
		String auditInfoId = createAuditInfo(params);
		LinkedList<String> paramList = new LinkedList<>(Arrays.asList(params));
		paramList.add(2, auditInfoId);
		
		try {
			HttpRequest httpRequest = submitAuditTask(paramList.toArray(new String[]{}));
			if (httpRequest.created()) {
				Map<String, Object> result = gson.fromJson(httpRequest.body(), Map.class);
				int batchId =  Double.valueOf(String.valueOf(result.get("id"))).intValue();
				String state = (String) result.get("state");
				
				while (state.toLowerCase().equals("starting") || state.toLowerCase().equals("running")) {
					TimeUnit.SECONDS.sleep(5);
					state = fetchRunningState(batchId);
				}
				
				if (!state.toLowerCase().equals("success")) {
					updateAuditState(auditInfoId, "失败");
				}
				
				return ReturnT.SUCCESS;
			} else {
				System.out.println("...->>>>>>>>"+httpRequest.body());
				updateAuditState(auditInfoId, "失败: 未能创建稽核任务");
				return ReturnT.FAIL;
			}
		} catch (Exception e){
			updateAuditState(auditInfoId, "失败");
			throw e;
		}
		
	}
	
	private void updateAuditState(String auditInfoId, String auditState) {
		Map<String, Object> param = new HashMap<>();
		param.put("finish_time", new Date());
		param.put("audit_state", auditState);
		param.put("audit_info_id", auditInfoId);
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		dbSession.createDySQLQuery("Audit_Info.updateAuditState", param).executeUpdate();
	}
	
	private String createAuditInfo(String... params) {
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		Map<String, Object> auditTask = new HashMap<>();
		String auditInfoId = UUID.randomUUID().toString();
		auditTask.put("audit_rule_id", params[0]);
		auditTask.put("audit_info_id", auditInfoId);
		auditTask.put("cost_time", -1);
		auditTask.put("create_time", new Date());
		auditTask.put("finish_time", Date.from(Instant.EPOCH));
		auditTask.put("num_error_records", -1);
		auditTask.put("num_records", -1);
		auditTask.put("batch", auditInfoId);
		auditTask.put("audit_state", "进行中");
		
		dbSession.createDySQLQuery("Audit_Info.auditInfoInsert", auditTask).executeUpdate();
		return auditInfoId;
	}
	
	private HttpRequest submitAuditTask(String... params) {
		params[1] = auditRuleName();
		
		Map<String, Object> args = new HashMap<String, Object>();
		args.put("args", params);
		args.put("file", Configs.get("LivyConfig.jarsPath"));
		String jsonStr = new Gson().toJson(args).toString();
		return HttpRequest.post(Configs.get("LivyConfig.livyPath"))
			.header("Content-Type", "application/json")
			.send(jsonStr);
	}
	
	@SuppressWarnings("unchecked")
	private String fetchRunningState(int batchId) {
		HttpRequest request = HttpRequest.get(Configs.get("LivyConfig.livyPath") + batchId);
		Map<String, Object> result = gson.fromJson(request.body(), Map.class);
		return (String) result.get("state");
	}
	
	public abstract String auditRuleName();

}
