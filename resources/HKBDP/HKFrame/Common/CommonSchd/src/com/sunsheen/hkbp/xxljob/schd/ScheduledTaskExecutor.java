package com.sunsheen.hkbp.xxljob.schd;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;

import com.sunsheen.hkbp.xxljob.mapper.XxlJobInfo;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.xxl.job.core.handler.IJobHandler;

public class ScheduledTaskExecutor implements IScheduledTaskExecutor {
	/**
	 * 真实执行器
	 * 
	 * @param jobHandler
	 * @param params
	 * @throws Exception
	 */
	public void runExecutor(IJobHandler jobHandler, XxlJobInfo params) throws Exception { 
		LocalDateTime currTime = LocalDateTime.now();
		String taskCronExpr = params.getJobCron();
		Object prevExecTime = params.getGlueUpdatetime();
		ZonedDateTime prevExecTimeNew = null;

		if (null != prevExecTime) {
			if (prevExecTime instanceof java.sql.Timestamp) {
				LocalDateTime localDateTime = ((java.sql.Timestamp) prevExecTime).toLocalDateTime();
				prevExecTimeNew = ZonedDateTime.of(localDateTime, ZoneId.systemDefault());
			} else if (prevExecTime instanceof java.sql.Date) {
				LocalDate localDate = ((java.sql.Date) prevExecTime).toLocalDate();
				prevExecTimeNew = ZonedDateTime.of(localDate, LocalTime.now(), ZoneId.systemDefault());
			}

			LocalDateTime nextExecution = CronUtils.getNextExecution(taskCronExpr, prevExecTimeNew);
			if (null != nextExecution && currTime.isAfter(nextExecution)) {
				/* 执行任务 */
				markTask(params, nextExecution);
				jobHandler.execute(new String[] { params.getExecutorParam() });
			}
		} else {
			markTask(params, LocalDateTime.now());
		}
	}

	/**
	 * 标记任务上一次执行时间
	 * 
	 * @param info
	 * @param prevExecTime
	 */
	private void markTask(XxlJobInfo params, LocalDateTime prevExecTime) {
		DBSession session = DataBaseUtil.getHibernateSession();
		try {
			session.beginTransaction();
			Map<String, Object> map = new HashMap<>();
			map.put("id", params.getId());
			map.put("glue_updatetime", Timestamp.valueOf(prevExecTime));
			session.createDySQLQuery("XxlJobInfoMapper.updateJob", map).executeUpdate();
			session.commit();
		} catch (Exception ex) {
			session.rollback();
		}
	}
}
