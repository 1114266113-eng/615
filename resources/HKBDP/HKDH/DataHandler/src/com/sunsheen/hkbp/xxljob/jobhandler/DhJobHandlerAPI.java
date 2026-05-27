package com.sunsheen.hkbp.xxljob.jobhandler;

import java.io.PrintWriter;
import java.io.StringWriter;

import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;

import org.jboss.seam.annotations.Name;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestBody;

import com.sunsheen.jfids.pm.core.ServiceContexts;
import com.sunsheen.jfids.pm.web.rest.api.BaseAPI;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.IJobHandler;
import com.xxl.job.core.handler.annotation.JobHander;


@Name("DhJobHandlerAPI")
@Path("dhJobHandlerAPI")
public class DhJobHandlerAPI extends BaseAPI {

	@Path("/doPost")
	@POST
	@Produces(MediaType.APPLICATION_JSON)
	@SuppressWarnings("unchecked")
	public ReturnT<String> execute(@RequestBody String configId) throws Exception {
		String a = "";
		try{
			if(configId!=null && !"".equals(configId)){
				//if(!ServiceContexts.getEngine().isStarted()){//判断该任务是否正在执行
				//if(!ServiceContexts.getEngine().g){//判断该任务是否正在执行
				ServiceContexts.getEngine().startProcessById(configId);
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
