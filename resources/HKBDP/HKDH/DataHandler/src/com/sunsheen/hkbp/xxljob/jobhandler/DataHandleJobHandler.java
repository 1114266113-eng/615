package com.sunsheen.hkbp.xxljob.jobhandler;

import java.io.PrintWriter;
import java.io.StringWriter;

import org.springframework.stereotype.Component;

import com.sunsheen.jfids.pm.core.ServiceContexts;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.IJobHandler;
import com.xxl.job.core.handler.annotation.JobHander;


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
@JobHander(value="DataHandleJobHandler")
@Component
public class DataHandleJobHandler extends IJobHandler {

	@Override
	public ReturnT<String> execute(String... params) throws Exception {
		String a = "";
		try{
			if(params[0]!=null && !"".equals(params[0])){
				//if(!ServiceContexts.getEngine().isStarted()){//判断该任务是否正在执行
				//if(!ServiceContexts.getEngine().g){//判断该任务是否正在执行
				ServiceContexts.getEngine().startProcessById(params[0]);
				//}else{//若该任务已经在执行，则提示并不执行
				//	throw new Exception("任务：["+params[0]+"]正在执行！不能重复发起！");
				//}
			}else{
				return new ReturnT(ReturnT.FAIL_CODE,"定时任务参数为空！请检查！");
			}
			return ReturnT.SUCCESS;
		}catch(RuntimeException e){
			e.printStackTrace();
			return new ReturnT(ReturnT.FAIL_CODE,getErrorMsg(e));
		}
		
	}
	
	public String getErrorMsg(RuntimeException e){
		StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw, true));
        String str = sw.toString();
        return str;
	}
}
