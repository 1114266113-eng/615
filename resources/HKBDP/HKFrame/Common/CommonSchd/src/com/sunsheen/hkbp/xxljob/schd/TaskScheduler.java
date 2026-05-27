package com.sunsheen.hkbp.xxljob.schd;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.hibernate.transform.Transformers;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

import com.sunsheen.hkbp.xxljob.jobhandler.DataInJobHandler;
import com.sunsheen.hkbp.xxljob.mapper.XxlJobInfo;
import com.sunsheen.jfids.slf4j.LoggerFactory;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.xxl.job.core.handler.IJobHandler;

public class TaskScheduler implements ApplicationContextAware { 
	private static final com.sunsheen.jfids.slf4j.Logger logger = LoggerFactory.getLogger(TaskScheduler.class);
	private static final Map<String, IJobHandler> TASK_HANDLER_REGISTRY = new ConcurrentHashMap<>();
	private static final EmptyJobHandler EMPTY_TASK_HANDLER = new EmptyJobHandler();
	private ScheduledTaskExecutor scheduledTaskExecutor;

	/**
	 * 构造函数
	 */
	public TaskScheduler() {
		this.regTaskHandler();
	}

	public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
		this.scheduledTaskExecutor = new ScheduledTaskExecutor();
	}

	/**
	 * 注册任务处理器
	 */
	private void regTaskHandler() {
		TASK_HANDLER_REGISTRY.put("DataInJobHandler", new DataInJobHandler());
	}

	/**
	 * 返回任务处理器
	 * 
	 * @param handlerType
	 *            处理器类型
	 * @return
	 */
	private static IJobHandler getTaskHandler(String handlerType) {
		if (null != handlerType && null != TASK_HANDLER_REGISTRY.get(handlerType)) {
			return TASK_HANDLER_REGISTRY.get(handlerType);
		}
		return EMPTY_TASK_HANDLER;
	}

	/**
	 * 执行任务
	 * 
	 * @throws Exception
	 */
	public void runTask() throws Exception {
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String, Object> params = new HashMap<>();
		params.put("pageNum", 0);
		params.put("pageSize", 10000);
		params.put("jobGroup", 1);
		params.put("jobDesc", null);
		params.put("executorHandler", null);

		List<HashMap<String, Object>> dataRows = session.createDySQLQuery("XxlJobInfoMapper.queryJobPage", params)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();

		logger.info(" >>>>>>>>>> Scheduled job info: {}", dataRows);

		XxlJobInfo info;
		if (null != dataRows && !dataRows.isEmpty()) {
			info = XxlJobInfo.wrap(dataRows.get(0));
			IJobHandler handler = getTaskHandler(null != info.getExecutorHandler() ? info.getExecutorHandler() : null);
			scheduledTaskExecutor.runExecutor(handler, info);
		}
	}

}
