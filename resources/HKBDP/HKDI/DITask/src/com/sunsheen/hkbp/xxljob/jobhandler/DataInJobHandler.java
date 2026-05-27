package com.sunsheen.hkbp.xxljob.jobhandler;

import com.sunsheen.hkbp.di.exe.DBTaskExecute;
import com.sunsheen.hkbp.di.exe.FTPTaskExecute;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.IJobHandler;
import com.xxl.job.core.handler.annotation.JobHander;

import org.hibernate.transform.Transformers;
import org.springframework.stereotype.Component;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;


/**
 * 任务Handler的一个Demo（Bean模式）
 * 
 * 开发步骤：
 * 1、新建一个继承com.xxl.job.core.handler.IJobHandler的Java类；
 * 2、该类被Spring容器扫描为Bean实例，如加“@Component”注解；
 * 3、添加 “@JobHander(value="自定义jobhandler名称")”注解，注解的value值为自定义的JobHandler名称，该名称对应的是调度中心新建任务的JobHandler属性的值。
 * 4、执行日志：需要通过 "XxlJobLogger.log" 打印执行日志；
 * 
 * @author xuxueli 2015-12-19 19:43:36
 */
//@JobHander(value="DataInJobHandler")
@Component
public class DataInJobHandler extends IJobHandler {

	@Override
	public ReturnT<String> execute(String... params) throws Exception {
		//XxlJobLogger.log("XXL-JOB, Hello World.");
	
		String configId = params[0];
		//根据配置id获取任务类型
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String,Object> taskInfo = new HashMap<String,Object>();
		taskInfo.put("inconfigid", configId);
		HashMap<String,Object> taskInfoMes = (HashMap<String, Object>) session.createDySQLQuery("DataAccessTaskSelect.selectTaskWay",taskInfo).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		//根据采集方式查询不同的数据
		if(taskInfoMes ==null){
			return new ReturnT(ReturnT.FAIL_CODE, "没有找到对应的任务配置类型信息！");
		}
		
		HashMap<String,Object> taskConfigInfo = null;
		try{
			if("db".equals(taskInfoMes.get("inway").toString())){//若是数据库采集
				DBTaskExecute dbTaskExecute = new DBTaskExecute();
				taskConfigInfo = (HashMap<String, Object>) session.createDySQLQuery("DataAccessTaskSelect.selectDBConfigInfo",taskInfo).
						setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
				dbTaskExecute.execute(taskConfigInfo);
			}else if("ftp".equals(taskInfoMes.get("inway").toString())){//若是ftp采集
				FTPTaskExecute ftpTaskExecute = new FTPTaskExecute();
				taskConfigInfo = (HashMap<String, Object>) session.createDySQLQuery("DataAccessTaskSelect.selectFTPConfigInfo",taskInfo).
						setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
				ftpTaskExecute.execute(taskConfigInfo);
			}
		}catch(Exception e){
			e.printStackTrace();
			return new ReturnT(ReturnT.FAIL_CODE, getErrorMsg(e));
		}finally{
			session.clear();
		}
		return ReturnT.SUCCESS;
	}
	
	public String getErrorMsg(Exception e){
		StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw, true));
        String str = sw.toString();
        return str;
	}
}
