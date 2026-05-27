package com.sunsheen.hkbp.xxljob.schedule.api;

import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;

@Name("com.sunsheen.hkbp.xxljob.schedule.api.JobInfoMgr")
public class JobInfoMgr {

	@SuppressWarnings("unchecked")
	@WebRemote
	public static Map<String, Object> addschedule(
			Map<String, Object> jobInfo) {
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
			return new JobInfoAPI().addschedule(id, jobGroup, jobCron, jobDesc,
					author, alarmEmail, executorRouteStrategy, executorHandler,
					executorParam, executorBlockStrategy, executorFailStrategy,
					glueType, glueSource, glueRemark, childJobKey);
		} catch (Exception e) {
			e.printStackTrace();
			return ReturnMsg.beanToMap(new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage()));
		}
	}

	@SuppressWarnings("unchecked")
	@WebRemote
	public static Map<String, Object> reschedule(Map<String, Object> jobInfo) {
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

	@SuppressWarnings("unchecked")
	@WebRemote
	public static Map<String, Object> delschedule(
			Map<String, Object> jobInfo) {
		String id = (String) jobInfo.get("id");
		try {
			return new JobInfoAPI().delschedule(id);
		} catch (Exception e) {
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		}
	}

	@SuppressWarnings("unchecked")
	@WebRemote
	public static Map<String, Object> pauseschedule(
			Map<String, Object> jobInfo) {
		String id = (String) jobInfo.get("id");
		try {
			return new JobInfoAPI().pauseschedule(id);
		} catch (Exception e) {
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		}
	}

	@SuppressWarnings("unchecked")
	@WebRemote
	public static Map<String, Object> resumeschedule(
			Map<String, Object> jobInfo) {
		String id = (String) jobInfo.get("id");
		try {
			return new JobInfoAPI().resumeschedule(id);
		} catch (Exception e) {
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		}
	}

	@SuppressWarnings("unchecked")
	@WebRemote
	public static Map<String, Object> triggerJob(Map<String, Object> jobInfo) {
		String id = (String) jobInfo.get("id");
		try {
			return new JobInfoAPI().triggerJob(id);
		} catch (Exception e) {
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		}
	}
}
