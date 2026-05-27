package com.sunsheen.hkbp.xxljob.mapper;

import java.util.Date;
import java.util.Map;

/**
 * xxl-job info
 * 
 * @author xuxueli 2016-1-12 18:25:49
 */
public class XxlJobInfo {
	private String id; // 主键ID (JobKey.name)
	private String jobGroup; // 执行器主键ID (JobKey.group)
	private String jobCron; // 任务执行CRON表达式 【base on quartz】
	private String jobDesc; 

	private Date addTime;
	private Date updateTime;

	private String author; // 负责人
	private String alarmEmail; // 报警邮件

	private String executorRouteStrategy; // 执行器路由策略
	private String executorHandler; // 执行器，任务Handler名称
	private String executorParam; // 执行器，任务参数
	private String executorBlockStrategy; // 阻塞处理策略
	private String executorFailStrategy; // 失败处理策略

	private String glueType; // GLUE类型 #com.xxl.job.core.glue.GlueTypeEnum
	private String glueSource; // GLUE源代码
	private String glueRemark; // GLUE备注
	private Date glueUpdatetime; // GLUE更新时间
	private String childJobKey; // 子任务ID，多个逗号分隔

	// copy from quartz
	private String jobStatus; // 任务状态 【base on quartz】

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getJobGroup() {
		return jobGroup;
	}

	public void setJobGroup(String jobGroup) {
		this.jobGroup = jobGroup;
	}

	public String getJobCron() {
		return jobCron;
	}

	public void setJobCron(String jobCron) {
		this.jobCron = jobCron;
	}

	public String getJobDesc() {
		return jobDesc;
	}

	public void setJobDesc(String jobDesc) {
		this.jobDesc = jobDesc;
	}

	public Date getAddTime() {
		return addTime;
	}

	public void setAddTime(Date addTime) {
		this.addTime = addTime;
	}

	public Date getUpdateTime() {
		return updateTime;
	}

	public void setUpdateTime(Date updateTime) {
		this.updateTime = updateTime;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public String getAlarmEmail() {
		return alarmEmail;
	}

	public void setAlarmEmail(String alarmEmail) {
		this.alarmEmail = alarmEmail;
	}

	public String getExecutorRouteStrategy() {
		return executorRouteStrategy;
	}

	public void setExecutorRouteStrategy(String executorRouteStrategy) {
		this.executorRouteStrategy = executorRouteStrategy;
	}

	public String getExecutorHandler() {
		return executorHandler;
	}

	public void setExecutorHandler(String executorHandler) {
		this.executorHandler = executorHandler;
	}

	public String getExecutorParam() {
		return executorParam;
	}

	public void setExecutorParam(String executorParam) {
		this.executorParam = executorParam;
	}

	public String getExecutorBlockStrategy() {
		return executorBlockStrategy;
	}

	public void setExecutorBlockStrategy(String executorBlockStrategy) {
		this.executorBlockStrategy = executorBlockStrategy;
	}

	public String getExecutorFailStrategy() {
		return executorFailStrategy;
	}

	public void setExecutorFailStrategy(String executorFailStrategy) {
		this.executorFailStrategy = executorFailStrategy;
	}

	public String getGlueType() {
		return glueType;
	}

	public void setGlueType(String glueType) {
		this.glueType = glueType;
	}

	public String getGlueSource() {
		return glueSource;
	}

	public void setGlueSource(String glueSource) {
		this.glueSource = glueSource;
	}

	public String getGlueRemark() {
		return glueRemark;
	}

	public void setGlueRemark(String glueRemark) {
		this.glueRemark = glueRemark;
	}

	public Date getGlueUpdatetime() {
		return glueUpdatetime;
	}

	public void setGlueUpdatetime(Date glueUpdatetime) {
		this.glueUpdatetime = glueUpdatetime;
	}

	public String getChildJobKey() {
		return childJobKey;
	}

	public void setChildJobKey(String childJobKey) {
		this.childJobKey = childJobKey;
	}

	public String getJobStatus() {
		return jobStatus;
	}

	public void setJobStatus(String jobStatus) {
		this.jobStatus = jobStatus;
	}

	public static XxlJobInfo wrap(Map params) {
		XxlJobInfo info = new XxlJobInfo();
		info.setId(null != params.get("id") ? params.get("id").toString() : "");
		info.setJobGroup(null != params.get("job_group") ? params.get("job_group").toString() : "");
		info.setJobCron(null != params.get("job_cron") ? params.get("job_cron").toString() : "");
		info.setJobDesc(null != params.get("job_desc") ? params.get("job_desc").toString() : "");
		info.setAddTime(null);
		info.setUpdateTime(null);
		info.setAuthor(null != params.get("author") ? params.get("author").toString() : "");
		info.setAlarmEmail(null != params.get("alarm_email") ? params.get("alarm_email").toString() : "");
		info.setExecutorRouteStrategy(null != params.get("executor_route_strategy") ? params.get("executor_route_strategy").toString() : "");
		info.setExecutorHandler(null != params.get("executor_handler") ? params.get("executor_handler").toString() : "");
		info.setExecutorParam(null != params.get("executor_param") ? params.get("executor_param").toString() : "");
		info.setExecutorBlockStrategy(null != params.get("executor_block_strategy") ? params.get("executor_block_strategy").toString() : "");
		info.setExecutorFailStrategy(null != params.get("executor_fail_strategy") ? params.get("executor_fail_strategy").toString() : "");
		info.setGlueType(null != params.get("glue_type") ? params.get("glue_type").toString() : "");
		info.setGlueSource(null != params.get("glue_source") ? params.get("glue_source").toString() : "");
		info.setGlueRemark(null != params.get("glue_remark") ? params.get("glue_remark").toString() : "");
		info.setGlueUpdatetime(null != params.get("glue_updatetime") ? (java.sql.Timestamp) params.get("glue_updatetime") : null);
		info.setChildJobKey(null != params.get("child_jobkey") ? params.get("child_jobkey").toString() : "");
		info.setJobStatus(null != params.get("job_status") ? params.get("job_status").toString() : "");
		return info;
	}

}
