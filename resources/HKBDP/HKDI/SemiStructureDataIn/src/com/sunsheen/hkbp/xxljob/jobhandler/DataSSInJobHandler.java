package com.sunsheen.hkbp.xxljob.jobhandler;

import com.sunsheen.jfids.bigdata.hkdi.ssdi.second.SemiStructedDiController;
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
@JobHander(value="DataSSInJobHandler")
@Component
public class DataSSInJobHandler extends IJobHandler {

	@Override
	public ReturnT<String> execute(String... params) throws Exception {
		//XxlJobLogger.log("XXL-JOB, Hello World.");
		
		Map<String,Object> retMap = new HashMap<String,Object>();
		String configId = params[0];
		//根据配置id获取任务类型
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String,Object> taskInfo = new HashMap<String,Object>();
		taskInfo.put("configid", configId);
		HashMap<String,Object> taskInfoMes = (HashMap<String, Object>) session.createDySQLQuery("SSDIConfigMgrSql.getSSDIConfigById",taskInfo).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		//根据采集方式查询不同的数据
		if(taskInfoMes ==null){
			return new ReturnT(ReturnT.FAIL_CODE, "没有找到对应的任务配置类型信息！");
		}
		
		HashMap<String,Object> taskConfigInfo = null;
		try{
			if("mongodb".equals(taskInfoMes.get("inway").toString())){//若是mongodb采集
				SemiStructedDiController controller = new SemiStructedDiController();
				retMap = controller.execute(taskInfoMes);
			}
		}catch(Exception e){
			e.printStackTrace();
			return new ReturnT(ReturnT.FAIL_CODE, getErrorMsg(e));
		}finally{
			session.clear();
		}

		if(retMap!=null){
			if(retMap.get("retcode")!=null&&retMap.get("retcode").equals(ReturnT.SUCCESS_CODE+"")){
				return ReturnT.SUCCESS;
			}else{
				return new ReturnT(ReturnT.FAIL_CODE, retMap.get("retmsg")==null?"采集任务异常！请查看日志！":retMap.get("retmsg").toString());
			}
		}else{
			return new ReturnT(ReturnT.FAIL_CODE, "采集任务异常！请查看日志！");
		}
		
	}
	
	public String getErrorMsg(Exception e){
		StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw, true));
        String str = sw.toString();
        return str;
	}
}
