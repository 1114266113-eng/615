package com.sunsheen.hkbp.xxljob.jobhandler;

import java.util.Map;
import java.util.UUID;

import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;

import org.jboss.seam.annotations.Name;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestBody;

import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.hkda.flow.ProcessEngineManager;
import com.sunsheen.jfids.pm.web.rest.api.BaseAPI;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.IJobHandler;
import com.xxl.job.core.handler.annotation.JobHander;
import com.xxl.job.core.log.XxlJobLogger;

@Name("DaJobHandlerAPI")
@Path("daJobHandlerAPI")
public class DaJobHandlerAPI extends BaseAPI {
	
	@Path("/doPost")
	@POST
	@Produces(MediaType.APPLICATION_JSON)
	@SuppressWarnings("unchecked")
	public ReturnT<String> execute(@RequestBody String executor_param) throws Exception {
		DBSession session = DataBaseUtil.getHibernateSession();
		ProcessEngineManager pem = new ProcessEngineManager();
		Map<String, Object> ret = null;
		String uuid = UUID.randomUUID().toString().substring(0, 32);
		try {
			ret = pem.sendRequest(executor_param);
			if (ret.get("batchId").equals("-1")) {
				session.createSQLQuery(
						"insert into da_schedule_log select "
								+ "'"+uuid+"'"
								+ ",a.id as xxl_job_qrtz_trigger_info_id,a.job_desc,a.executor_param,0 as execution_status,"
								+ "'"+ret.get("log").toString().trim().replace("'", "")+"'"
								+ ",CURRENT_DATE() from xxl_job_qrtz_trigger_info a where a.executor_param="
								+ "'"+executor_param+"'").executeUpdate();
				return ReturnT.FAIL;
			} else {
				ret = pem.getResponse(ret.get("batchId").toString());
				while (!ret.get("batchId").equals("0")) {
					ret = pem.getResponse(ret.get("batchId").toString());
				}
				Map<String, Object> getMap = new Gson().fromJson(ret.get("log")
						.toString(), Map.class);
				if (getMap.get("state").equals("success")) {
					session.createSQLQuery(
							"insert into da_schedule_log select "
									+ "'"+uuid+"'"
									+ ",a.id as xxl_job_qrtz_trigger_info_id,a.job_desc,a.executor_param,1 as execution_status,"
									+ "'"+getMap.get("log").toString().trim().replace("'", "")+"'"
									+ ",CURRENT_DATE() from xxl_job_qrtz_trigger_info a where a.executor_param="
									+ "'"+executor_param+"'").executeUpdate();
					return ReturnT.SUCCESS;
				}else{
					session.createSQLQuery(
							"insert into da_schedule_log select "
									+ "'"+uuid+"'"
									+ ",a.id as xxl_job_qrtz_trigger_info_id,a.job_desc,a.executor_param,0 as execution_status,"
									+ "'"+getMap.get("log").toString().trim().replace("'", "")+"'"
									+ ",CURRENT_DATE() from xxl_job_qrtz_trigger_info a where a.executor_param="
									+ "'"+executor_param+"'").executeUpdate();
					return ReturnT.FAIL;
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			return ReturnT.FAIL;
		}
	}

}
