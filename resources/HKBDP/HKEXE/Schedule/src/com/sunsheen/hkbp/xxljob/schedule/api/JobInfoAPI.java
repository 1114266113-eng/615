package com.sunsheen.hkbp.xxljob.schedule.api;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import com.sunsheen.hearken.common.config.ReadConfig;
import com.sunsheen.hkbp.common.net.http.HttpUtils;
import com.sunsheen.jfids.gson.Gson;

/**
 * 调度任务API接口
 * 
 * @author wangbiao
 *
 */
public class JobInfoAPI {

	// 有错，待完善
	public Map<String, Object> pageList(String start, String limit)
			throws IOException {
		Map<String, Object> jobinfo = new HashMap<String, Object>();
		jobinfo.put("start", start);
		jobinfo.put("limit", limit);
		String ret = HttpUtils.post(ScheduleUtils.getUrl(
				ReadConfig.getConfig("ScheduleCenter.JobInfo"),
				ReadConfig.getConfig("ScheduleCenter.JobInfoList")), jobinfo);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}

	/**
	 * 添加定调度任务，添加完成任务就进入执行中
	 * 
	 * @param id
	 *            调度任务Key，自己生成uuid传入
	 * @param jobGroup
	 *            执行器组
	 * @param jobCron
	 *            定时任务时间表达式
	 * @param jobDesc
	 *            任务描述
	 * @param author
	 *            负责人
	 * @param alarmEmail
	 *            报警邮件
	 * @param executorRouteStrategy
	 *            路由策略
	 * @param executorHandler
	 *            JobHandler执行类
	 * @param executorParam
	 *            执行参数
	 * @param executorBlockStrategy
	 *            阻塞处理策略
	 * @param executorFailStrategy
	 *            失败处理策略
	 * @param glueType
	 *            运行模式
	 * @param glueSource
	 *            脚本源码
	 * @param glueRemark
	 *            脚本描述
	 * @param childJobKey
	 *            子任务Key
	 * @return
	 * @throws Exception
	 */
	public Map<String, Object> addschedule(String id, String jobGroup,
			String jobCron, String jobDesc, String author, String alarmEmail,
			String executorRouteStrategy, String executorHandler,
			String executorParam, String executorBlockStrategy,
			String executorFailStrategy, String glueType, String glueSource,
			String glueRemark, String childJobKey) throws Exception {
		Map<String, Object> jobinfo = new HashMap<String, Object>();
		jobinfo.put("id", id);
		jobinfo.put("jobGroup", jobGroup);
		jobinfo.put("jobCron", jobCron);
		jobinfo.put("jobDesc", jobDesc);
		jobinfo.put("author", author);
		jobinfo.put("alarmEmail", alarmEmail);
		jobinfo.put("executorHandler", executorHandler);
		jobinfo.put("executorParam", executorParam);
		jobinfo.put("childJobKey", childJobKey);
		jobinfo.put("glueRemark", glueRemark);
		if (executorRouteStrategy != null && !"".equals(executorRouteStrategy)) {
			jobinfo.put("executorRouteStrategy", executorRouteStrategy);
		}
		if (executorBlockStrategy != null && !"".equals(executorBlockStrategy)) {
			jobinfo.put("executorBlockStrategy", executorBlockStrategy);
		}
		if (executorFailStrategy != null && !"".equals(executorFailStrategy)) {
			jobinfo.put("executorFailStrategy", executorFailStrategy);
		}
		if (glueType != null && !"".equals(glueType)) {
			jobinfo.put("glueType", glueType);
			if ("BEAN".equals(glueType)) {
				jobinfo.put("glueSource", "");
			} else if ("GLUE_GROOVY".equals(glueType)) {
				jobinfo.put("glueSource",
						ReadConfig.getConfig("ScheduleConfig.glueJavaSource"));
			} else if ("GLUE_SHELL".equals(glueType)) {
				jobinfo.put("glueSource",
						ReadConfig.getConfig("ScheduleConfig.glueShellSource"));
			} else if ("GLUE_PYTHON".equals(glueType)) {
				jobinfo.put("glueSource",
						ReadConfig.getConfig("ScheduleConfig.gluePythonSource"));
			} else {
				throw new Exception("功能未完善，请联系调度基础开发负责人");
			}
		}
		String ret = HttpUtils.post(ScheduleUtils.getUrl(
				ReadConfig.getConfig("ScheduleCenter.JobInfo"),
				ReadConfig.getConfig("ScheduleCenter.JobInfoAdd")), jobinfo);
		System.out.println(jobinfo);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}

	/**
	 * 修改调度任务，修改后任务状态与修改前一直，如：修改前为暂停，修改后也为暂停
	 * 
	 * @param id
	 *            调度任务Key
	 * @param jobCron
	 *            定时任务时间表达式
	 * @param jobDesc
	 *            任务描述
	 * @param author
	 *            负责人
	 * @param alarmEmail
	 *            报警邮件
	 * @param executorHandler
	 *            JobHandler执行类
	 * @param executorBlockStrategy
	 *            阻塞处理策略
	 * @param executorFailStrategy
	 *            失败处理策略
	 * @param childJobKey
	 *            子任务Key
	 * @return
	 * @throws Exception
	 */
	public Map<String, Object> reschedule(String id, String jobCron,
			String jobDesc, String author, String alarmEmail,
			String executorHandler, String executorParam,
			String executorBlockStrategy, String executorFailStrategy,
			String childJobKey, String executorRouteStrategy) throws Exception {
		Map<String, Object> jobinfo = new HashMap<String, Object>();
		jobinfo.put("id", id);
		jobinfo.put("jobCron", jobCron);
		jobinfo.put("jobDesc", jobDesc);
		jobinfo.put("author", author);
		jobinfo.put("alarmEmail", alarmEmail);
		jobinfo.put("executorHandler", executorHandler);
		jobinfo.put("executorParam", executorParam);
		jobinfo.put("childJobKey", childJobKey);
		jobinfo.put("executorRouteStrategy", executorRouteStrategy);
		jobinfo.put("executorBlockStrategy", executorBlockStrategy);
		jobinfo.put("executorFailStrategy", executorFailStrategy);
		String ret = HttpUtils.post(ScheduleUtils.getUrl(
				ReadConfig.getConfig("ScheduleCenter.JobInfo"),
				ReadConfig.getConfig("ScheduleCenter.JobInfoRe")), jobinfo);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}

	/**
	 * 删除调度任务
	 * 
	 * @param id
	 *            调度任务Key
	 * @return
	 * @throws Exception
	 */
	public Map<String, Object> delschedule(String id) throws Exception {
		Map<String, Object> jobinfo = new HashMap<String, Object>();
		jobinfo.put("id", id);
		String ret = HttpUtils.post(ScheduleUtils.getUrl(
				ReadConfig.getConfig("ScheduleCenter.JobInfo"),
				ReadConfig.getConfig("ScheduleCenter.JobInfoDel")), jobinfo);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}

	/**
	 * 暂停调度任务
	 * 
	 * @param id
	 *            调度任务Key
	 * @return
	 * @throws Exception
	 */
	public Map<String, Object> pauseschedule(String id) throws Exception {
		Map<String, Object> jobinfo = new HashMap<String, Object>();
		jobinfo.put("id", id);
		String ret = HttpUtils.post(ScheduleUtils.getUrl(
				ReadConfig.getConfig("ScheduleCenter.JobInfo"),
				ReadConfig.getConfig("ScheduleCenter.JobInfoPause")), jobinfo);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}

	/**
	 * 恢复调度任务
	 * 
	 * @param id
	 *            调度任务Key
	 * @return
	 * @throws Exception
	 */
	public Map<String, Object> resumeschedule(String id) throws Exception {
		Map<String, Object> jobinfo = new HashMap<String, Object>();
		jobinfo.put("id", id);
		String ret = HttpUtils.post(ScheduleUtils.getUrl(
				ReadConfig.getConfig("ScheduleCenter.JobInfo"),
				ReadConfig.getConfig("ScheduleCenter.JobInfoResume")), jobinfo);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}

	/**
	 * 立即执行调度任务
	 * 
	 * @param id
	 *            调度任务Key
	 * @return
	 * @throws Exception
	 */
	public Map<String, Object> triggerJob(String id) throws Exception {
		Map<String, Object> jobinfo = new HashMap<String, Object>();
		jobinfo.put("id", id);
		String ret = HttpUtils
				.post(ScheduleUtils.getUrl(
						ReadConfig.getConfig("ScheduleCenter.JobInfo"),
						ReadConfig.getConfig("ScheduleCenter.JobInfoTrigger")),
						jobinfo);
		Map<String, Object> map = new Gson().fromJson(ret, Map.class);
		return map;
	}
}
