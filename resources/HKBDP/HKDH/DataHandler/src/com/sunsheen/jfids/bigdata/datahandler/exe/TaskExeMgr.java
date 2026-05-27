package com.sunsheen.jfids.bigdata.datahandler.exe;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoAPI;
import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoMgr;
import com.sunsheen.jfids.pm.core.ServiceContexts;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.jfids.bigdata.datahandler.exe.TaskExeMgr")
public class TaskExeMgr {
	
	
	
	@WebRemote
	public Map<String, Object> exe(HashMap<String, Object> map){
		Map<String,Object> ret = new HashMap<String,Object>();
		try {
			ServiceContexts.getEngine().startProcessById((String) map.get("id"));
			ret.put("code", ReturnMsg.SUCCESS_CODE);
			ret.put("msg", "正在执行");
		} catch (Exception e) {
			e.printStackTrace();
			ret.put("code", ReturnMsg.FAIL_CODE);
			ret.put("msg", "立即执行失败");
		}
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> addschedule(HashMap<String, Object> jobInfo,HashMap<String, Object> taskdata){
		DBSession session=DataBaseUtil.getHibernateSession();
		String sch_config_id = (String) jobInfo.get("jobInfoId");
		String id = (String) jobInfo.get("jobInfoId");
		String jobGroup = (String) jobInfo.get("jobGroup");
		String jobCron = (String) jobInfo.get("jobCron");
		String jobDesc = (String) jobInfo.get("jobDesc");
		String author = (String) jobInfo.get("author");
		String alarmEmail = (String) jobInfo.get("alarmEmail");
		String executorRouteStrategy = (String) jobInfo.get("executorRouteStrategy");
		String executorHandler = (String) jobInfo.get("executorHandler");
		String executorParam = (String) jobInfo.get("executorParam");
		String executorBlockStrategy = (String) jobInfo.get("executorBlockStrategy");
		String executorFailStrategy = (String) jobInfo.get("executorFailStrategy");
		String glueType = (String) jobInfo.get("glueType");
		String glueSource = (String) jobInfo.get("glueSource");
		String glueRemark = (String) jobInfo.get("glueRemark");
		String childJobKey = (String) jobInfo.get("childJobKey");
		try {
			Map params = new HashMap();
			params.put("schid", sch_config_id);
			params.put("pmid", executorParam);
			session.createDySQLQuery("SchMessageMgr.updateSchId", params).executeUpdate();

			Map<String, Object> jobinfomsg = new JobInfoAPI().addschedule(id, jobGroup, jobCron, jobDesc,
					author, alarmEmail, executorRouteStrategy, executorHandler,
					executorParam, executorBlockStrategy, executorFailStrategy,
					glueType, glueSource, glueRemark, childJobKey);
			session.commit();
			return jobinfomsg;
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			return ReturnMsg.beanToMap(new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage()));
		}finally{
			session.close();
		}
	}
	@WebRemote
	public Map<String, Object> reschedule(HashMap<String, Object> jobInfo){
		String id = (String) jobInfo.get("id");
		String jobGroup = Integer.toString(((Double) jobInfo.get("jobGroup")).intValue());
		String jobCron = (String) jobInfo.get("jobCron");
		String jobDesc = (String) jobInfo.get("jobDesc");
		String author = (String) jobInfo.get("author");
		String alarmEmail = (String) jobInfo.get("alarmEmail");
		String executorRouteStrategy = (String) jobInfo.get("executorRouteStrategy");
		String executorHandler = (String) jobInfo.get("executorHandler");
		String executorParam = (String) jobInfo.get("executorParam");
		String executorBlockStrategy = (String) jobInfo.get("executorBlockStrategy");
		String executorFailStrategy = (String) jobInfo.get("executorFailStrategy");
		String childJobKey = (String) jobInfo.get("childJobKey");
		try {
			return new JobInfoAPI().reschedule(id, jobCron, jobDesc, author, alarmEmail, executorHandler, executorParam, executorBlockStrategy, executorFailStrategy, childJobKey, executorRouteStrategy);
		} catch (Exception e) {
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		}
	}
	@WebRemote
	public Map<String, Object> resumeschedule(HashMap<String, Object> jobInfo){
		DBSession session=DataBaseUtil.getHibernateSession();		
		String id = (String) jobInfo.get("sch_config_id");
		try {
			Map params = new HashMap();
			params.put("state", "01");
			params.put("schid", id);
			session.createDySQLQuery("SchMessageMgr.updateSchState", params).executeUpdate();
			Map<String, Object> jobinfomsg = new JobInfoAPI().resumeschedule(id);
			session.commit();
			return jobinfomsg;
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		} finally{
			session.close();
		}
	}
	@WebRemote
	public Map<String, Object> pauseschedule(HashMap<String, Object> jobInfo){
		DBSession session=DataBaseUtil.getHibernateSession();		
		String id = (String) jobInfo.get("sch_config_id");
		try {
			Map params = new HashMap();
			params.put("state", "02");
			params.put("schid", id);
			session.createDySQLQuery("SchMessageMgr.updateSchState", params).executeUpdate();
			Map<String, Object> jobinfomsg = new JobInfoAPI().pauseschedule(id);
			session.commit();
			return jobinfomsg;
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		} finally{
			session.close();
		}
	}
	@WebRemote
	public Map<String, Object> delschedule(HashMap<String, Object> jobInfo){
		DBSession session=DataBaseUtil.getHibernateSession();		
		String id = (String) jobInfo.get("sch_config_id");
		try {
			Map params = new HashMap();
			params.put("schid", id);
			session.createDySQLQuery("SchMessageMgr.removeSchId", params).executeUpdate();
			Map<String, Object> jobinfomsg = new JobInfoAPI().delschedule(id);
			session.commit();
			return jobinfomsg;
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		} finally{
			session.close();
		}
	}
	@WebRemote
	public static Map<String, Object> triggerJob(Map<String, Object> jobInfo) {
		String id = (String) jobInfo.get("sch_config_id");
		try {
			return new JobInfoAPI().triggerJob(id);
		} catch (Exception e) {
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		}
	}
}
